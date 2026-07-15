package com.hotel.management.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ChannelConfigRequest {
    private String channelCode;
    private String channelName;
    private BigDecimal commissionRate;
    private Boolean isActive;
    private Integer sortOrder;
    private String remark;
}
