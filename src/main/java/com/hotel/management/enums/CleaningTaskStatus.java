package com.hotel.management.enums;

public enum CleaningTaskStatus {
    PENDING("待处理"),
    IN_PROGRESS("进行中"),
    COMPLETED("已完成");

    private final String label;

    CleaningTaskStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
