package com.hotel.management.controller;

import com.hotel.management.dto.ApiResponse;
import com.hotel.management.dto.DashboardStats;
import com.hotel.management.dto.DashboardStatsV2;
import com.hotel.management.service.DashboardService;
import com.hotel.management.service.DashboardServiceV2;
import com.hotel.management.service.DataAggregationService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DashboardController {

    private final DashboardService dashboardService;
    private final DashboardServiceV2 dashboardServiceV2;
    private final DataAggregationService aggregationService;

    /** 原有基础统计接口，保留向后兼容 */
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<DashboardStats>> getDashboardStats() {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getStats()));
    }

    /** 增强版仪表盘统计（经营总览驾驶舱） */
    @GetMapping("/stats/v2")
    public ResponseEntity<ApiResponse<DashboardStatsV2>> getDashboardStatsV2(
            @RequestParam(defaultValue = "7") int days) {
        return ResponseEntity.ok(ApiResponse.success(dashboardServiceV2.getStatsV2(days)));
    }

    /** 手动触发数据聚合（指定日期范围），仅管理员可用 */
    @PostMapping("/aggregate")
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<ApiResponse<String>> triggerAggregation(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        aggregationService.aggregateDateRange(start, end);
        return ResponseEntity.ok(ApiResponse.success("聚合完成: " + start + " ~ " + end));
    }
}