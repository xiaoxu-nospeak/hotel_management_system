package com.hotel.management.controller;

import com.hotel.management.dto.ApiResponse;
import com.hotel.management.dto.GuestRequest;
import com.hotel.management.entity.Guest;
import com.hotel.management.service.GuestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/guests")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class GuestController {

    private final GuestService guestService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Guest>>> getAllGuests() {
        return ResponseEntity.ok(ApiResponse.success(guestService.findAll()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Guest>> getGuestById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(guestService.findById(id)));
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<Guest>>> searchGuests(@RequestParam String keyword) {
        return ResponseEntity.ok(ApiResponse.success(guestService.search(keyword)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Guest>> createGuest(@Valid @RequestBody GuestRequest request) {
        return ResponseEntity.ok(ApiResponse.success("客户创建成功", guestService.create(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Guest>> updateGuest(@PathVariable Long id, @Valid @RequestBody GuestRequest request) {
        return ResponseEntity.ok(ApiResponse.success("客户更新成功", guestService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteGuest(@PathVariable Long id) {
        guestService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("客户删除成功", null));
    }
}


