package com.hotel.management.enums;

public enum MemberLevel {
    REGULAR("普通会员"),
    SILVER("白银会员"),
    GOLD("黄金会员"),
    PLATINUM("白金会员"),
    DIAMOND("钻石会员");

    private final String label;

    MemberLevel(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
