package com.hotel.management.service;

import com.hotel.management.dto.PageResult;
import com.hotel.management.dto.ReviewRequest;
import com.hotel.management.entity.Guest;
import com.hotel.management.entity.Reservation;
import com.hotel.management.entity.Review;
import com.hotel.management.enums.ReviewCategory;
import com.hotel.management.enums.ReviewType;
import com.hotel.management.repository.GuestRepository;
import com.hotel.management.repository.ReservationRepository;
import com.hotel.management.repository.ReviewRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final GuestRepository guestRepository;
    private final ReservationRepository reservationRepository;

    public PageResult<Review> findPage(int page, int size, String type, String category, Boolean resolved) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "reviewDate"));
        // 简化：使用全量查询后内存筛选（数据量不大），生产环境应改为 JPA Specification
        List<Review> all = reviewRepository.findAll();
        var filtered = all.stream()
                .filter(r -> type == null || type.isBlank() || r.getReviewType().name().equals(type))
                .filter(r -> category == null || category.isBlank() || r.getCategory().name().equals(category))
                .filter(r -> resolved == null || r.getIsResolved().equals(resolved))
                .toList();

        int start = Math.min(page * size, filtered.size());
        int end = Math.min(start + size, filtered.size());
        List<Review> content = filtered.subList(start, end);

        PageResult<Review> result = new PageResult<>();
        result.setContent(content);
        result.setPage(page);
        result.setSize(size);
        result.setTotalElements(filtered.size());
        result.setTotalPages((int) Math.ceil((double) filtered.size() / size));
        result.setFirst(page == 0);
        result.setLast(end >= filtered.size());
        return result;
    }

    public Review findById(Long id) {
        return reviewRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("评价不存在: " + id));
    }

    @Transactional
    public Review create(ReviewRequest request) {
        Review review = new Review();
        review.setRating(request.getRating() != null ? request.getRating() : 5);
        review.setTitle(request.getTitle());
        review.setContent(request.getContent());
        review.setChannel(request.getChannel() != null ? request.getChannel() : "IN_HOUSE");
        review.setReviewDate(request.getReviewDate() != null ? request.getReviewDate() : LocalDate.now());
        review.setIsResolved(false);

        if (request.getReviewType() != null && !request.getReviewType().isBlank()) {
            review.setReviewType(ReviewType.valueOf(request.getReviewType()));
        }
        if (request.getCategory() != null && !request.getCategory().isBlank()) {
            review.setCategory(ReviewCategory.valueOf(request.getCategory()));
        }
        if (request.getSentimentScore() != null) {
            review.setSentimentScore(request.getSentimentScore());
        }

        if (request.getGuestId() != null) {
            Guest guest = guestRepository.findById(request.getGuestId())
                    .orElseThrow(() -> new EntityNotFoundException("客户不存在: " + request.getGuestId()));
            review.setGuest(guest);
        }
        if (request.getReservationId() != null) {
            Reservation reservation = reservationRepository.findById(request.getReservationId())
                    .orElseThrow(() -> new EntityNotFoundException("预订不存在: " + request.getReservationId()));
            review.setReservation(reservation);
        }

        return reviewRepository.save(review);
    }

    @Transactional
    public Review update(Long id, ReviewRequest request) {
        Review review = findById(id);
        if (request.getRating() != null) review.setRating(request.getRating());
        if (request.getTitle() != null) review.setTitle(request.getTitle());
        if (request.getContent() != null) review.setContent(request.getContent());
        if (request.getReviewType() != null && !request.getReviewType().isBlank()) {
            review.setReviewType(ReviewType.valueOf(request.getReviewType()));
        }
        if (request.getCategory() != null && !request.getCategory().isBlank()) {
            review.setCategory(ReviewCategory.valueOf(request.getCategory()));
        }
        if (request.getSentimentScore() != null) review.setSentimentScore(request.getSentimentScore());
        return reviewRepository.save(review);
    }

    @Transactional
    public Review reply(Long id, String replyContent, String handledBy) {
        Review review = findById(id);
        review.setReplyContent(replyContent);
        review.setHandledBy(handledBy);
        review.setHandledAt(LocalDateTime.now());
        review.setIsResolved(true);
        return reviewRepository.save(review);
    }

    @Transactional
    public Review resolve(Long id) {
        Review review = findById(id);
        review.setIsResolved(true);
        review.setHandledAt(LocalDateTime.now());
        return reviewRepository.save(review);
    }

    @Transactional
    public void delete(Long id) {
        reviewRepository.deleteById(id);
    }

    /**
     * 评价统计：评分分布、分类统计、平均分、每日评分趋势
     */
    public Map<String, Object> getStats(int days) {
        LocalDate start = LocalDate.now().minusDays(days);
        LocalDate end = LocalDate.now();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("avgRating", reviewRepository.avgRatingInRange(start, end));
        stats.put("avgSentiment", reviewRepository.avgSentimentInRange(start, end));
        stats.put("countByType", reviewRepository.countByTypeInRange(start, end));
        stats.put("countByCategory", reviewRepository.countByCategoryInRange(start, end));
        stats.put("unresolvedCount", reviewRepository.countUnresolved());

        // Phase 4 新增：评分分布 (1-5星各多少条)
        List<Object[]> ratingDist = reviewRepository.countByRatingInRange(start, end);
        Map<Integer, Long> ratingMap = new LinkedHashMap<>();
        for (int i = 5; i >= 1; i--) ratingMap.put(i, 0L);
        for (Object[] row : ratingDist) {
            ratingMap.put(((Number) row[0]).intValue(), ((Number) row[1]).longValue());
        }
        stats.put("ratingDistribution", ratingMap);

        // Phase 4 新增：每日平均评分趋势
        List<Object[]> dailyAvg = reviewRepository.avgRatingByDay(start, end);
        List<Map<String, Object>> trend = new ArrayList<>();
        for (Object[] row : dailyAvg) {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", row[0].toString());
            point.put("avgRating", row[1] != null ? ((Number) row[1]).doubleValue() : 0);
            trend.add(point);
        }
        stats.put("dailyRatingTrend", trend);

        // Phase 4 新增：未解决差评数
        stats.put("unresolvedNegativeCount", reviewRepository.countUnresolvedByType(ReviewType.NEGATIVE));

        return stats;
    }
}
