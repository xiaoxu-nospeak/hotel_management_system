package com.hotel.management.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ReservationRequest {
    @NotNull(message = "客户ID不能为空")
    private Long guestId;

    @NotNull(message = "房间ID不能为空")
    private Long roomId;

    @NotNull(message = "入住日期不能为空")
    @FutureOrPresent(message = "入住日期不能是过去")
    private LocalDate checkInDate;

    @NotNull(message = "退房日期不能为空")
    @Future(message = "退房日期必须是未来日期")
    private LocalDate checkOutDate;

    private String remark;
}