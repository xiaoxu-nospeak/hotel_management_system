package com.hotel.management.enums;

public enum RoomStatus {
    AVAILABLE("空闲"),
    OCCUPIED("已入住"),
    CLEANING("清洁中"),
    MAINTENANCE("维修中");

    private final String label;

    RoomStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

