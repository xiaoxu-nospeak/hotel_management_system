package com.hotel.management.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class ReviewRequest {
    private Long guestId;
    private Long reservationId;
    private String channel;
    private Integer rating;
    private String title;
    private String content;
    private String reviewType;    // POSITIVE / NEGATIVE / NEUTRAL
    private String category;      // ROOM / SERVICE / FACILITY / FOOD / HYGIENE / NOISE / GENERAL
    private BigDecimal sentimentScore;
    private LocalDate reviewDate;
}
