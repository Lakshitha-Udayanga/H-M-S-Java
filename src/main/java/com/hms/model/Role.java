package com.hms.model;

public enum Role {
    ADMIN("Administrator"),
    DOCTOR("Doctor"),
    RECEPTIONIST("Receptionist"),
    NURSE("Nurse"),
    PHARMACIST("Pharmacist"),
    LAB_TECH("Lab Technician"),
    CASHIER("Billing & Cashier");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static Role fromString(String value) {
        if (value == null) return RECEPTIONIST;
        return Role.valueOf(value.trim().toUpperCase());
    }

    @Override
    public String toString() {
        return displayName;
    }
}
