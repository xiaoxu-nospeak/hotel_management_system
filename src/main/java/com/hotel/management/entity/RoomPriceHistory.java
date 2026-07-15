package com.hotel.management.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "room_price_history")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoomPriceHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_type", nullable = false, length = 50)
    private String roomType;

    @Column(nullable = false, length = 30)
    private String channel;

    @Column(name = "listed_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal listedPrice;

    @Column(name = "effective_date", nullable = false)
    private LocalDate effectiveDate;

    @Column(name = "created_by", length = 50)
    private String createdBy;

    @Column(length = 200)
    private String remark;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
