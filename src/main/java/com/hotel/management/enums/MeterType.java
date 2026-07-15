package com.hotel.management.enums;

public enum MeterType {
    ELECTRICITY("电力", "kWh"),
    WATER("水", "m³"),
    GAS("燃气", "m³"),
    HVAC("暖通空调", "hours");

    private final String label;
    private final String unit;

    MeterType(String label, String unit) {
        this.label = label;
        this.unit = unit;
    }

    public String getLabel() {
        return label;
    }

    public String getUnit() {
        return unit;
    }
}
