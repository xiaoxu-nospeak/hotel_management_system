package com.hotel.management.repository;

import com.hotel.management.entity.DailyOperationStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DailyOperationStatRepository extends JpaRepository<DailyOperationStat, Long> {

    Optional<DailyOperationStat> findByStatDate(LocalDate statDate);

    List<DailyOperationStat> findByStatDateBetweenOrderByStatDateAsc(LocalDate start, LocalDate end);

    @Query("SELECT d FROM DailyOperationStat d WHERE d.statDate BETWEEN :start AND :end ORDER BY d.statDate DESC")
    List<DailyOperationStat> findByDateRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT COALESCE(SUM(d.totalRevenue), 0) FROM DailyOperationStat d WHERE d.statDate BETWEEN :start AND :end")
    java.math.BigDecimal sumRevenueByDateRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT COALESCE(AVG(d.occupancyRate), 0) FROM DailyOperationStat d WHERE d.statDate BETWEEN :start AND :end")
    java.math.BigDecimal avgOccupancyRateByDateRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT COALESCE(AVG(d.adr), 0) FROM DailyOperationStat d WHERE d.statDate BETWEEN :start AND :end")
    java.math.BigDecimal avgAdrByDateRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT COALESCE(SUM(d.roomRevenue), 0) FROM DailyOperationStat d WHERE d.statDate BETWEEN :start AND :end")
    java.math.BigDecimal sumRoomRevenueByDateRange(@Param("start") LocalDate start, @Param("end") LocalDate end);
}
