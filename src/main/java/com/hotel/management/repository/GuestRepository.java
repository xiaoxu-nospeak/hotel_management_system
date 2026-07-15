package com.hotel.management.repository;

import com.hotel.management.entity.Guest;
import com.hotel.management.enums.MemberLevel;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GuestRepository extends JpaRepository<Guest, Long> {

    Optional<Guest> findByPhone(String phone);

    Optional<Guest> findByIdCard(String idCard);

    List<Guest> findByMemberLevel(MemberLevel memberLevel);

    @Query("SELECT g FROM Guest g WHERE g.name LIKE %:keyword% OR g.phone LIKE %:keyword%")
    List<Guest> searchByKeyword(@Param("keyword") String keyword);

    @Query("SELECT COUNT(g) FROM Guest g")
    Long countTotalGuests();

    // === 客户分析查询 ===

    @Query("SELECT g.memberLevel, COUNT(g), COALESCE(AVG(g.totalSpent), 0), COALESCE(AVG(g.totalVisits), 0) " +
           "FROM Guest g GROUP BY g.memberLevel")
    List<Object[]> groupByMemberLevel();

    @Query("SELECT g.sourceRegion, COUNT(g), COALESCE(SUM(g.totalSpent), 0) " +
           "FROM Guest g WHERE g.sourceRegion IS NOT NULL GROUP BY g.sourceRegion ORDER BY SUM(g.totalSpent) DESC")
    List<Object[]> groupBySourceRegion();

    @Query("SELECT g.travelPurpose, COUNT(g), COALESCE(AVG(g.totalSpent), 0) " +
           "FROM Guest g GROUP BY g.travelPurpose")
    List<Object[]> groupByTravelPurpose();

    @Query("SELECT g FROM Guest g ORDER BY g.totalSpent DESC")
    List<Guest> findTopSpenders(Pageable pageable);
}