package com.hotel.management.enums;

public enum CleaningTaskType {
    ROUTINE("日常清洁"),
    DEEP_CLEAN("深度清洁"),
    CHECKOUT("退房清洁"),
    EMERGENCY("紧急清洁");

    private final String label;

    CleaningTaskType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
