package com.hotel.management.repository;

import com.hotel.management.entity.Ledger;
import com.hotel.management.enums.LedgerType;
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

    // === Phase 5: 收支分类查询 ===

    @Query("SELECT l.category, SUM(l.amount) FROM Ledger l WHERE l.ledgerType = :type AND l.transactionDate BETWEEN :start AND :end GROUP BY l.category")
    List<Object[]> sumByCategoryAndType(@Param("type") LedgerType type, @Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT SUM(l.amount) FROM Ledger l WHERE l.ledgerType = :type AND l.transactionDate BETWEEN :start AND :end")
    BigDecimal sumByType(@Param("type") LedgerType type, @Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT FUNCTION('YEAR', l.transactionDate) AS yr, FUNCTION('MONTH', l.transactionDate) AS mo, " +
           "l.ledgerType, SUM(l.amount) " +
           "FROM Ledger l WHERE l.transactionDate BETWEEN :start AND :end " +
           "GROUP BY FUNCTION('YEAR', l.transactionDate), FUNCTION('MONTH', l.transactionDate), l.ledgerType " +
           "ORDER BY yr, mo, l.ledgerType")
    List<Object[]> monthlySumByType(@Param("start") LocalDate start, @Param("end") LocalDate end);
}