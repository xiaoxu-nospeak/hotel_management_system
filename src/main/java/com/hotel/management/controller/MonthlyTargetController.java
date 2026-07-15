package com.hotel.management.controller;

import com.hotel.management.dto.ApiResponse;
import com.hotel.management.dto.MonthlyTargetRequest;
import com.hotel.management.entity.MonthlyTarget;
import com.hotel.management.service.MonthlyTargetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/targets")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class MonthlyTargetController {

    private final MonthlyTargetService monthlyTargetService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<MonthlyTarget>>> getTargetsByYear(
            @RequestParam int year) {
        return ResponseEntity.ok(ApiResponse.success(monthlyTargetService.findByYear(year)));
    }

    @GetMapping("/{year}/{month}")
    public ResponseEntity<ApiResponse<MonthlyTarget>> getTarget(
            @PathVariable int year, @PathVariable int month) {
        return ResponseEntity.ok(ApiResponse.success(monthlyTargetService.findByYearMonth(year, month)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<MonthlyTarget>> createOrUpdateTarget(
            @Valid @RequestBody MonthlyTargetRequest request) {
        return ResponseEntity.ok(ApiResponse.success("目标保存成功", monthlyTargetService.createOrUpdate(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<MonthlyTarget>> updateTarget(
            @PathVariable Long id, @Valid @RequestBody MonthlyTargetRequest request) {
        return ResponseEntity.ok(ApiResponse.success("目标更新成功", monthlyTargetService.update(id, request)));
    }
}
