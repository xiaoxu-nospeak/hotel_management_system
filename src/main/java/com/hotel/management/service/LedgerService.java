package com.hotel.management.service;

import com.hotel.management.dto.LedgerRequest;
import com.hotel.management.entity.Ledger;
import com.hotel.management.enums.LedgerType;
import com.hotel.management.repository.LedgerRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LedgerService {

    private final LedgerRepository ledgerRepository;

    public List<Ledger> findAll() {
        // 返回最近30条，按日期倒序
        return ledgerRepository.findTop30ByOrderByTransactionDateDesc();
    }

    public Ledger findById(Long id) {
        return ledgerRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("记录不存在: " + id));
    }

    public List<Ledger> findByCategory(String category) {
        return ledgerRepository.findByCategory(category);
    }

    public List<Ledger> findByDateRange(LocalDate start, LocalDate end) {
        return ledgerRepository.findByTransactionDateBetween(start, end);
    }

    @Transactional
    public Ledger create(LedgerRequest request) {
        Ledger ledger = new Ledger();
        ledger.setCategory(request.getCategory());
        ledger.setItemName(request.getItemName());
        ledger.setAmount(request.getAmount());
        ledger.setTransactionDate(request.getTransactionDate());
        ledger.setDescription(request.getDescription());
        ledger.setCreatedBy(request.getCreatedBy());
        if (request.getLedgerType() != null && !request.getLedgerType().isBlank()) {
            ledger.setLedgerType(LedgerType.valueOf(request.getLedgerType()));
        }
        return ledgerRepository.save(ledger);
    }

    @Transactional
    public Ledger update(Long id, LedgerRequest request) {
        Ledger ledger = findById(id);
        ledger.setCategory(request.getCategory());
        ledger.setItemName(request.getItemName());
        ledger.setAmount(request.getAmount());
        ledger.setTransactionDate(request.getTransactionDate());
        ledger.setDescription(request.getDescription());
        if (request.getLedgerType() != null && !request.getLedgerType().isBlank()) {
            ledger.setLedgerType(LedgerType.valueOf(request.getLedgerType()));
        }
        return ledgerRepository.save(ledger);
    }

    @Transactional
    public void delete(Long id) {
        ledgerRepository.deleteById(id);
    }

    // 【修复】传入今天的日期
    public BigDecimal sumTodayNonRoomRevenue() {
        BigDecimal result = ledgerRepository.sumTodayNonRoomRevenue(LocalDate.now());
        return result != null ? result : BigDecimal.ZERO;
    }

    public List<Object[]> getCategoryStats(LocalDate start, LocalDate end) {
        return ledgerRepository.sumByCategory(start, end);
    }

    public BigDecimal sumByDateRange(LocalDate start, LocalDate end) {
        BigDecimal result = ledgerRepository.sumByDateRange(start, end);
        return result != null ? result : BigDecimal.ZERO;
    }

    // === Phase 5: 支出分析 ===

    public List<Object[]> getExpenseByCategory(LocalDate start, LocalDate end) {
        return ledgerRepository.sumByCategoryAndType(LedgerType.EXPENSE, start, end);
    }

    public BigDecimal getExpenseTotal(LocalDate start, LocalDate end) {
        BigDecimal result = ledgerRepository.sumByType(LedgerType.EXPENSE, start, end);
        return result != null ? result : BigDecimal.ZERO;
    }

    public List<Object[]> getMonthlyComparison(LocalDate start, LocalDate end) {
        return ledgerRepository.monthlySumByType(start, end);
    }
}