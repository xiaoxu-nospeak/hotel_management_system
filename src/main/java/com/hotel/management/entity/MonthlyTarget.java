package com.hotel.management.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "monthly_targets")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MonthlyTarget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "target_year", nullable = false)
    private Integer targetYear;

    @Column(name = "target_month", nullable = false)
    private Integer targetMonth;

    @Column(name = "revenue_target", precision = 12, scale = 2)
    private BigDecimal revenueTarget = BigDecimal.ZERO;

    @Column(name = "occupancy_target", precision = 5, scale = 2)
    private BigDecimal occupancyTarget = BigDecimal.ZERO;

    @Column(name = "adr_target", precision = 10, scale = 2)
    private BigDecimal adrTarget = BigDecimal.ZERO;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
