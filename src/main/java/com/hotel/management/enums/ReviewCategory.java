package com.hotel.management.enums;

public enum ReviewCategory {
    ROOM("客房"),
    SERVICE("服务"),
    FACILITY("设施"),
    FOOD("餐饮"),
    HYGIENE("卫生"),
    NOISE("噪音"),
    GENERAL("综合");

    private final String label;

    ReviewCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
