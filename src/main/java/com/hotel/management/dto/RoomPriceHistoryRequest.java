package com.hotel.management.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class RoomPriceHistoryRequest {

    private String roomType;
    private String channel;
    private BigDecimal listedPrice;
    private LocalDate effectiveDate;
    private String createdBy;
    private String remark;
}
