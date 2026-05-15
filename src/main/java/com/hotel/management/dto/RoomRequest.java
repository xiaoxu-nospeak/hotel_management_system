package com.hotel.management.dto;

import com.hotel.management.enums.RoomStatus;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class RoomRequest {
    @NotBlank(message = "房间号不能为空")
    @Size(max = 10, message = "房间号长度不能超过10")
    private String roomNumber;

    @NotBlank(message = "房型不能为空")
    private String roomType;

    @NotBlank(message = "楼层不能为空")
    private String floor;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.01", message = "价格必须大于0")
    private BigDecimal price;

    private RoomStatus status = RoomStatus.AVAILABLE;
    private Integer capacity = 2;
    private String description;
}