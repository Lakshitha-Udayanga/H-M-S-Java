package com.hms.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;

public final class DateUtil {
    public static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");
    public static final DateTimeFormatter DISPLAY_DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
    public static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("hh:mm a");
    public static final DateTimeFormatter TIME_24 = DateTimeFormatter.ofPattern("HH:mm");

    private DateUtil() {}

    public static String formatDate(LocalDate date) {
        return date == null ? "-" : date.format(DISPLAY_DATE);
    }

    public static String formatDateTime(LocalDateTime dt) {
        return dt == null ? "-" : dt.format(DISPLAY_DATE_TIME);
    }

    public static String formatTime(LocalTime time) {
        return time == null ? "-" : time.format(DISPLAY_TIME);
    }

    public static int calculateAge(LocalDate dob) {
        if (dob == null) return 0;
        LocalDate now = LocalDate.now();
        if (dob.isAfter(now)) return 0;
        return Period.between(dob, now).getYears();
    }
}
