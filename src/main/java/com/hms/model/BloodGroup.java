package com.hms.model;

public enum BloodGroup {
    A_POS("A+"), A_NEG("A-"),
    B_POS("B+"), B_NEG("B-"),
    O_POS("O+"), O_NEG("O-"),
    AB_POS("AB+"), AB_NEG("AB-");

    private final String label;

    BloodGroup(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static BloodGroup fromLabel(String label) {
        if (label == null) return O_POS;
        for (BloodGroup bg : values()) {
            if (bg.label.equalsIgnoreCase(label.trim()) || bg.name().equalsIgnoreCase(label.trim())) {
                return bg;
            }
        }
        return O_POS;
    }

    @Override
    public String toString() {
        return label;
    }
}
