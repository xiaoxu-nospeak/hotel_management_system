package com.hotel.management.dto;

import com.hotel.management.enums.MeterType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class EnergyRecordRequest {

    private Long roomId;
    private MeterType meterType;
    private BigDecimal consumptionValue;
    private BigDecimal unitCost;
    private LocalDate readingDate;
    private String remark;
}
