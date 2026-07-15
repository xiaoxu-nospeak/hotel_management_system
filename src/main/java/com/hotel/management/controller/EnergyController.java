package com.hotel.management.controller;

import com.hotel.management.dto.ApiResponse;
import com.hotel.management.dto.EnergyRecordRequest;
import com.hotel.management.entity.EnergyConsumption;
import com.hotel.management.service.EnergyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/energy")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class EnergyController {

    private final EnergyService energyService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<EnergyConsumption>>> getByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(energyService.findByDateRange(start, end)));
    }

    @GetMapping("/room/{roomId}")
    public ResponseEntity<ApiResponse<List<EnergyConsumption>>> getByRoom(
            @PathVariable Long roomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(energyService.findByRoomAndDateRange(roomId, start, end)));
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getSummaryByType(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(energyService.getSummaryByType(start, end)));
    }

    @GetMapping("/ranking")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getCostRanking(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(energyService.getCostRankingByRoom(start, end)));
    }

    @GetMapping("/monthly-trend")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getMonthlyTrend(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(energyService.getMonthlyTrend(start, end)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<EnergyConsumption>> create(
            @Valid @RequestBody EnergyRecordRequest request) {
        return ResponseEntity.ok(ApiResponse.success("能耗记录创建成功", energyService.create(request)));
    }
}
