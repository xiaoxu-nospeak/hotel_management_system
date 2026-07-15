package com.hotel.management.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "daily_operation_stat")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DailyOperationStat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "stat_date", nullable = false, unique = true)
    private LocalDate statDate;

    @Column(name = "total_rooms", nullable = false)
    private Integer totalRooms = 0;

    @Column(name = "available_rooms", nullable = false)
    private Integer availableRooms = 0;

    @Column(name = "occupied_rooms", nullable = false)
    private Integer occupiedRooms = 0;

    @Column(name = "occupancy_rate", precision = 5, scale = 2)
    private BigDecimal occupancyRate = BigDecimal.ZERO;

    @Column(name = "room_revenue", precision = 12, scale = 2)
    private BigDecimal roomRevenue = BigDecimal.ZERO;

    @Column(name = "other_revenue", precision = 12, scale = 2)
    private BigDecimal otherRevenue = BigDecimal.ZERO;

    @Column(name = "total_revenue", precision = 12, scale = 2)
    private BigDecimal totalRevenue = BigDecimal.ZERO;

    @Column(precision = 10, scale = 2)
    private BigDecimal adr = BigDecimal.ZERO;

    @Column(precision = 10, scale = 2)
    private BigDecimal revpar = BigDecimal.ZERO;

    @Column(name = "check_in_count")
    private Integer checkInCount = 0;

    @Column(name = "check_out_count")
    private Integer checkOutCount = 0;

    @Column(name = "new_reservations")
    private Integer newReservations = 0;

    @Column(name = "cancelled_count")
    private Integer cancelledCount = 0;

    @Column(name = "avg_stay_nights", precision = 4, scale = 2)
    private BigDecimal avgStayNights = BigDecimal.ZERO;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
