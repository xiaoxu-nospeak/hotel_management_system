package com.hotel.management.enums;

public enum LedgerType {
    INCOME("收入"),
    EXPENSE("支出");

    private final String label;

    LedgerType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
