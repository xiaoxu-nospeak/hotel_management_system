package com.hotel.management.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class RevenueSummaryResponse {

    private BigDecimal totalRevenue;
    private BigDecimal roomRevenue;
    private BigDecimal otherRevenue;
    private BigDecimal avgCommissionRate;

    private List<ChannelStatItem> channelStats;
    private List<RoomTypeStatItem> roomTypeStats;

    @Data
    public static class ChannelStatItem {
        private String channel;
        private String channelName;
        private Long bookingCount;
        private Long roomNights;
        private BigDecimal revenue;
        private BigDecimal avgPrice;
        private Long cancelledCount;
        private BigDecimal cancelRate;
        private BigDecimal commissionRate;
        private BigDecimal netRevenue;
    }

    @Data
    public static class RoomTypeStatItem {
        private String roomType;
        private Long roomNights;
        private BigDecimal revenue;
        private BigDecimal avgPrice;
        private BigDecimal occupancyRate;
    }
}
