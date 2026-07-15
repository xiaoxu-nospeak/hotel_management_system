package com.hotel.management.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class MonthlyTargetRequest {
    private Integer targetYear;
    private Integer targetMonth;
    private BigDecimal revenueTarget;
    private BigDecimal occupancyTarget;
    private BigDecimal adrTarget;
}
