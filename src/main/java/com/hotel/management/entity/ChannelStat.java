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
@Table(name = "channel_stat")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChannelStat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "stat_date", nullable = false)
    private LocalDate statDate;

    @Column(nullable = false, length = 30)
    private String channel;

    @Column(name = "booking_count")
    private Integer bookingCount = 0;

    @Column(name = "room_nights")
    private Integer roomNights = 0;

    @Column(precision = 12, scale = 2)
    private BigDecimal revenue = BigDecimal.ZERO;

    @Column(name = "avg_price", precision = 10, scale = 2)
    private BigDecimal avgPrice = BigDecimal.ZERO;

    @Column(name = "cancelled_count")
    private Integer cancelledCount = 0;

    @Column(name = "cancel_rate", precision = 5, scale = 2)
    private BigDecimal cancelRate = BigDecimal.ZERO;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
