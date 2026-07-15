package com.hotel.management.entity;

import com.hotel.management.enums.MemberLevel;
import com.hotel.management.enums.TravelPurpose;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "guests")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Guest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 20)
    private String phone;

    @Column(length = 100)
    private String email;

    @Column(name = "id_card", length = 18, unique = true)
    private String idCard;

    @Enumerated(EnumType.STRING)
    @Column(name = "member_level", length = 20)
    private MemberLevel memberLevel = MemberLevel.REGULAR;

    @Column(name = "total_visits")
    private Integer totalVisits = 0;

    @Column(name = "total_spent", precision = 12, scale = 2)
    private BigDecimal totalSpent = BigDecimal.ZERO;

    @Column(name = "source_region", length = 50)
    private String sourceRegion;

    @Enumerated(EnumType.STRING)
    @Column(name = "travel_purpose", length = 20)
    private TravelPurpose travelPurpose = TravelPurpose.OTHER;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
