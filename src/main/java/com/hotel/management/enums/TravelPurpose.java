package com.hotel.management.enums;

public enum TravelPurpose {
    BUSINESS("商务"),
    TOURISM("旅游"),
    FAMILY("家庭"),
    COUPLE("情侣"),
    OTHER("其他");

    private final String label;

    TravelPurpose(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
