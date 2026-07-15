package com.hotel.management.enums;

public enum SourceType {
    WALK_IN("散客"),
    ONLINE_BOOKING("线上预订"),
    CORPORATE("协议客户"),
    MEMBER("会员"),
    OTA("OTA平台");

    private final String label;

    SourceType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
