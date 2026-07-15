package com.hotel.management.repository;

import com.hotel.management.entity.Review;
import com.hotel.management.enums.ReviewType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByGuestId(Long guestId);

    List<Review> findByReservationId(Long reservationId);

    List<Review> findByReviewType(ReviewType reviewType);

    List<Review> findByIsResolvedFalse();

    List<Review> findByReviewDateBetween(LocalDate start, LocalDate end);

    @Query("SELECT r.reviewType, COUNT(r) FROM Review r WHERE r.reviewDate BETWEEN :start AND :end GROUP BY r.reviewType")
    List<Object[]> countByTypeInRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT r.category, COUNT(r) FROM Review r WHERE r.reviewDate BETWEEN :start AND :end GROUP BY r.category")
    List<Object[]> countByCategoryInRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT COALESCE(AVG(r.rating), 0) FROM Review r WHERE r.reviewDate BETWEEN :start AND :end")
    BigDecimal avgRatingInRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT COALESCE(AVG(r.sentimentScore), 0) FROM Review r WHERE r.reviewDate BETWEEN :start AND :end")
    BigDecimal avgSentimentInRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT COUNT(r) FROM Review r WHERE r.isResolved = false")
    Long countUnresolved();

    // === Phase 4: 服务质量分析 ===

    @Query("SELECT r.rating, COUNT(r) FROM Review r WHERE r.reviewDate BETWEEN :start AND :end GROUP BY r.rating ORDER BY r.rating DESC")
    List<Object[]> countByRatingInRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT r.reviewDate, AVG(r.rating) FROM Review r WHERE r.reviewDate BETWEEN :start AND :end GROUP BY r.reviewDate ORDER BY r.reviewDate")
    List<Object[]> avgRatingByDay(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT COUNT(r) FROM Review r WHERE r.reviewType = :type AND r.isResolved = false")
    Long countUnresolvedByType(@Param("type") ReviewType type);
}
