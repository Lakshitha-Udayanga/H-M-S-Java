package com.hms.model;

public enum PaymentMethod {
    CASH("Cash"),
    CARD("Credit Card"),
    INSURANCE("Insurance"),
    BANK_TRANSFER("Bank Transfer");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static PaymentMethod fromString(String v) {
        if (v == null) return CASH;
        return valueOf(v.trim().toUpperCase());
    }

    @Override
    public String toString() {
        return label;
    }
}
