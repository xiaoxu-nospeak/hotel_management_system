package com.hotel.management.controller;

import com.hotel.management.dto.ApiResponse;
import com.hotel.management.dto.LedgerRequest;
import com.hotel.management.entity.Ledger;
import com.hotel.management.service.LedgerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/ledger")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class LedgerController {
    private final LedgerService ledgerService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Ledger>>> getAll() {
        return ResponseEntity.ok(ApiResponse.success(ledgerService.findAll()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Ledger>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(ledgerService.findById(id)));
    }

    @GetMapping("/category/{category}")
    public ResponseEntity<ApiResponse<List<Ledger>>> getByCategory(@PathVariable String category) {
        return ResponseEntity.ok(ApiResponse.success(ledgerService.findByCategory(category)));
    }

    @GetMapping("/range")
    public ResponseEntity<ApiResponse<List<Ledger>>> getByDateRange(
            @RequestParam LocalDate start,
            @RequestParam LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(ledgerService.findByDateRange(start, end)));
    }

    @GetMapping("/stats/today")
    public ResponseEntity<ApiResponse<BigDecimal>> getTodayRevenue() {
        return ResponseEntity.ok(ApiResponse.success(ledgerService.sumTodayNonRoomRevenue()));
    }

    @GetMapping("/stats/category")
    public ResponseEntity<ApiResponse<List<Object[]>>> getCategoryStats(
            @RequestParam LocalDate start,
            @RequestParam LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(ledgerService.getCategoryStats(start, end)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Ledger>> create(@Valid @RequestBody LedgerRequest request) {
        return ResponseEntity.ok(ApiResponse.success("记录添加成功", ledgerService.create(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Ledger>> update(@PathVariable Long id, @Valid @RequestBody LedgerRequest request) {
        return ResponseEntity.ok(ApiResponse.success("记录更新成功", ledgerService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        ledgerService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("记录删除成功", null));
    }

    // === Phase 5: 支出分析 ===

    @GetMapping("/monthly-comparison")
    public ResponseEntity<ApiResponse<List<Object[]>>> getMonthlyComparison(
            @RequestParam LocalDate start,
            @RequestParam LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(ledgerService.getMonthlyComparison(start, end)));
    }

    @GetMapping("/expense/category")
    public ResponseEntity<ApiResponse<List<Object[]>>> getExpenseByCategory(
            @RequestParam LocalDate start,
            @RequestParam LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(ledgerService.getExpenseByCategory(start, end)));
    }

    @GetMapping("/expense/total")
    public ResponseEntity<ApiResponse<BigDecimal>> getExpenseTotal(
            @RequestParam LocalDate start,
            @RequestParam LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(ledgerService.getExpenseTotal(start, end)));
    }
}
