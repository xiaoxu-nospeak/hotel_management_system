package com.hotel.management.controller;

import com.hotel.management.dto.ApiResponse;
import com.hotel.management.dto.CleaningTaskRequest;
import com.hotel.management.dto.PageResult;
import com.hotel.management.entity.CleaningTask;
import com.hotel.management.service.CleaningTaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cleaning-tasks")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class CleaningTaskController {

    private final CleaningTaskService cleaningTaskService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResult<CleaningTask>>> getCleaningTasks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.success(
                cleaningTaskService.findPage(page, size, status, date)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CleaningTask>> getCleaningTaskById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(cleaningTaskService.findById(id)));
    }

    @GetMapping("/by-date")
    public ResponseEntity<ApiResponse<List<CleaningTask>>> getByDate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.success(cleaningTaskService.findByDate(date)));
    }

    @GetMapping("/today")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getTodayOverview() {
        return ResponseEntity.ok(ApiResponse.success(cleaningTaskService.getTodayOverview()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CleaningTask>> createCleaningTask(
            @Valid @RequestBody CleaningTaskRequest request) {
        return ResponseEntity.ok(ApiResponse.success("清洁任务创建成功", cleaningTaskService.create(request)));
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<ApiResponse<CleaningTask>> startTask(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("任务已开始", cleaningTaskService.start(id)));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<CleaningTask>> completeTask(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("任务已完成", cleaningTaskService.complete(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CleaningTask>> updateCleaningTask(
            @PathVariable Long id, @Valid @RequestBody CleaningTaskRequest request) {
        return ResponseEntity.ok(ApiResponse.success("清洁任务更新成功", cleaningTaskService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCleaningTask(@PathVariable Long id) {
        cleaningTaskService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("清洁任务已删除", null));
    }
}
