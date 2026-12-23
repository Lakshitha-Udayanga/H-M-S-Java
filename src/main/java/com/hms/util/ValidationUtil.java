package com.hms.util;

import com.hms.model.HmsException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.regex.Pattern;

public final class ValidationUtil {
    // Sri Lankan NIC: 9 digits + V/X (old format) OR 12 digits (new format)
    private static final Pattern SL_NIC_PATTERN = Pattern.compile("^([0-9]{9}[vVxX]|[0-9]{12})$");
    // Sri Lankan phone: 07XXXXXXXX, +947XXXXXXXX, 011XXXXXXX, etc.
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(\\+94|0)?[0-9]{9,10}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private ValidationUtil() {}

    public static boolean isValidNic(String nic) {
        return nic != null && SL_NIC_PATTERN.matcher(nic.trim()).matches();
    }

    public static boolean isValidPhone(String phone) {
        if (phone == null) return false;
        String cleaned = phone.replaceAll("[\\s-]", "");
        return PHONE_PATTERN.matcher(cleaned).matches();
    }

    public static boolean isValidEmail(String email) {
        if (email == null || email.trim().isEmpty()) return true; // optional field
        return EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new HmsException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static String requireValidNic(String nic) {
        String trimmed = requireNonBlank(nic, "NIC Number");
        if (!isValidNic(trimmed)) {
            throw new HmsException("Invalid Sri Lankan NIC format. Use 9 digits + V/X (e.g., 921452310V) or 12 digits (e.g., 199214502310).");
        }
        return trimmed.toUpperCase();
    }

    public static String requireValidPhone(String phone, String fieldName) {
        String trimmed = requireNonBlank(phone, fieldName);
        if (!isValidPhone(trimmed)) {
            throw new HmsException("Invalid " + fieldName + ". Use a valid 10-digit Sri Lankan phone number (e.g., 0771234567).");
        }
        return trimmed.replaceAll("[\\s-]", "");
    }

    public static BigDecimal parseNonNegativeMoney(String value, String fieldName) {
        String trimmed = requireNonBlank(value, fieldName);
        try {
            BigDecimal amount = new BigDecimal(trimmed.replace(",", "")).setScale(2, RoundingMode.HALF_UP);
            if (amount.compareTo(BigDecimal.ZERO) < 0) {
                throw new HmsException(fieldName + " cannot be negative.");
            }
            return amount;
        } catch (NumberFormatException ex) {
            throw new HmsException(fieldName + " must be a valid monetary number.");
        }
    }

    public static LocalDate requirePastOrTodayDate(LocalDate date, String fieldName) {
        if (date == null) {
            throw new HmsException(fieldName + " is required.");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new HmsException(fieldName + " cannot be in the future.");
        }
        return date;
    }

    public static String formatCurrency(BigDecimal amount) {
        BigDecimal safe = amount == null ? BigDecimal.ZERO : amount;
        return String.format("LKR %,.2f", safe.setScale(2, RoundingMode.HALF_UP));
    }
}
