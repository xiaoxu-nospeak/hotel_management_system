package com.hotel.management.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 增强版仪表盘统计数据，用于经营总览驾驶舱
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatsV2 {

    // === 基础指标 ===
    private Long totalRooms;
    private Long availableRooms;
    private Long occupiedRooms;
    private Long occupiedRate;         // 入住率(%)
    private BigDecimal todayRevenue;
    private Long todayReservations;
    private Long totalGuests;
    private Long checkedInToday;

    // === 行业核心指标 ===
    private BigDecimal adr;            // 平均每日房价 (Average Daily Rate)
    private BigDecimal revpar;         // 单房收益 (Revenue Per Available Room)

    // === 趋势数据 ===
    private List<TrendPoint> revenueTrend;       // 近 7/30 天营收趋势
    private List<TrendPoint> occupancyTrend;     // 近 7/30 天入住率趋势

    // === 目标完成度 ===
    private TargetProgress revenueProgress;      // 当月营收目标完成度
    private TargetProgress occupancyProgress;    // 当月出租率目标完成度

    // === 渠道分布 ===
    private List<ChannelDistribution> channelDistribution;

    // === 房型收益排行 ===
    private List<RoomTypeRevenue> roomTypeRevenues;

    // === 异常预警 ===
    private List<Alert> alerts;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TrendPoint {
        private String date;
        private BigDecimal value;
        private BigDecimal compareValue;  // 同比/环比值(可选)
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TargetProgress {
        private BigDecimal current;
        private BigDecimal target;
        private BigDecimal progress;  // 百分比
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChannelDistribution {
        private String channel;
        private String channelName;
        private Long bookingCount;
        private BigDecimal revenue;
        private BigDecimal avgPrice;
        private BigDecimal percentage;  // 营收占比(%)
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RoomTypeRevenue {
        private String roomType;
        private Long roomNights;          // 占用间夜数（聚合表 SUM(occupiedRooms)）
        private BigDecimal revenue;
        private BigDecimal avgPrice;      // 间夜均价 = revenue / roomNights
        private BigDecimal occupancyRate;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Alert {
        private String type;       // REVENUE / OCCUPANCY / CANCEL_RATE / etc.
        private String level;      // WARNING / CRITICAL
        private String message;
        private String metric;
        private BigDecimal value;
        private BigDecimal threshold;
    }
}
