package com.hms.model;

public enum BedStatus {
    AVAILABLE("Available"),
    OCCUPIED("Occupied"),
    MAINTENANCE("Maintenance");

    private final String label;

    BedStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static BedStatus fromString(String v) {
        if (v == null) return AVAILABLE;
        return valueOf(v.trim().toUpperCase());
    }

    @Override
    public String toString() {
        return label;
    }
}
