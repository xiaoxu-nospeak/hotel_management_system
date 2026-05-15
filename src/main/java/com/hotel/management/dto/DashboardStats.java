package com.hotel.management.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStats {
    private Long totalRooms;
    private Long availableRooms;
    private Long occupiedRooms;
    private Long occupiedRate;
    private BigDecimal todayRevenue;
    private Long todayReservations;
    private Long totalGuests;
    private Long checkedInToday;
}