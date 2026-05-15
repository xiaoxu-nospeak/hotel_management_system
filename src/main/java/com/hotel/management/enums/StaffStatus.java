package com.hotel.management.enums;

public enum StaffStatus {
    ACTIVE("在职"),
    INACTIVE("离职"),
    ON_LEAVE("休假");

    private final String label;

    StaffStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
