package com.hotel.management.controller;

import com.hotel.management.dto.ApiResponse;
import com.hotel.management.entity.Staff;
import com.hotel.management.enums.StaffStatus;
import com.hotel.management.service.StaffService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/staff")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class StaffController {

    private final StaffService staffService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Staff>>> getAllStaff() {
        return ResponseEntity.ok(ApiResponse.success(staffService.findAll()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Staff>> getStaffById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(staffService.findById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Staff>> createStaff(@RequestBody Staff staff) {
        return ResponseEntity.ok(ApiResponse.success("员工创建成功", staffService.create(staff)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Staff>> updateStaff(@PathVariable Long id, @RequestBody Staff staff) {
        return ResponseEntity.ok(ApiResponse.success("员工更新成功", staffService.update(id, staff)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<Staff>> updateStaffStatus(@PathVariable Long id, @RequestParam StaffStatus status) {
        return ResponseEntity.ok(ApiResponse.success("状态更新成功", staffService.updateStatus(id, status)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteStaff(@PathVariable Long id) {
        staffService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("员工删除成功", null));
    }
}