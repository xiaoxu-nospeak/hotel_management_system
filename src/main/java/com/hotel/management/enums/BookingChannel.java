package com.hotel.management.enums;

public enum BookingChannel {
    OFFLINE("线下散客"),
    MEMBER_APP("会员直销"),
    CTRIP("携程"),
    MEITUAN("美团"),
    FLIGGY("飞猪"),
    CORPORATE("协议单位"),
    OTHER_OTA("其他OTA");

    private final String label;

    BookingChannel(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
