package com.hotel.management.enums;

public enum ReviewType {
    POSITIVE("好评"),
    NEGATIVE("差评"),
    NEUTRAL("中评");

    private final String label;

    ReviewType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
