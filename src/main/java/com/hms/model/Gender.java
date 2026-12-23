package com.hms.model;

public enum Gender {
    MALE("Male"),
    FEMALE("Female"),
    OTHER("Other");

    private final String label;

    Gender(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static Gender fromString(String value) {
        if (value == null) return OTHER;
        for (Gender g : values()) {
            if (g.name().equalsIgnoreCase(value.trim()) || g.label.equalsIgnoreCase(value.trim())) {
                return g;
            }
        }
        return OTHER;
    }

    @Override
    public String toString() {
        return label;
    }
}
