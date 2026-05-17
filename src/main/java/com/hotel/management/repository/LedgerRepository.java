package com.hotel.management.repository;

import com.hotel.management.entity.Ledger;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface LedgerRepository extends JpaRepository<Ledger, Long> {

    List<Ledger> findByCategory(String category);

    List<Ledger> findByTransactionDateBetween(LocalDate start, LocalDate end);

    @Query("SELECT l.category, SUM(l.amount) FROM Ledger l WHERE l.transactionDate BETWEEN :start AND :end GROUP BY l.category")
    List<Object[]> sumByCategory(@Param("start") LocalDate start, @Param("end") LocalDate end);

    // 【修复】使用 LocalDate 参数替代 CURRENT_DATE，避免时区问题
    @Query("SELECT SUM(l.amount) FROM Ledger l WHERE l.transactionDate = :today")
    BigDecimal sumTodayNonRoomRevenue(@Param("today") LocalDate today);

    @Query("SELECT SUM(l.amount) FROM Ledger l WHERE l.transactionDate BETWEEN :start AND :end")
    BigDecimal sumByDateRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    // 查询最近30条记录，按日期倒序
    List<Ledger> findTop30ByOrderByTransactionDateDesc();
}