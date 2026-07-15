package com.hotel.management.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class ReservationRequest {
    private Long guestId;

    @NotNull(message = "房间ID不能为空")
    private Long roomId;

    @NotNull(message = "入住日期不能为空")
    @FutureOrPresent(message = "入住日期不能是过去")
    private LocalDate checkInDate;

    @NotNull(message = "退房日期不能为空")
    @Future(message = "退房日期必须是未来日期")
    private LocalDate checkOutDate;

    // 【新增】金额可手动修改
    @DecimalMin(value = "0.01", message = "金额必须大于0")
    private BigDecimal amount;

    private String remark;

    private String channel;

    private String sourceType;
}