package com.hms.model;

public enum AppointmentStatus {
    SCHEDULED("Scheduled"),
    CHECKED_IN("Checked-In"),
    IN_CONSULTATION("In Consultation"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    private final String label;

    AppointmentStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static AppointmentStatus fromString(String v) {
        if (v == null) return SCHEDULED;
        return valueOf(v.trim().toUpperCase());
    }

    @Override
    public String toString() {
        return label;
    }
}
