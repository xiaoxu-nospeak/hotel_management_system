package com.hotel.management.controller;

import com.hotel.management.dto.ApiResponse;
import com.hotel.management.dto.ReservationRequest;
import com.hotel.management.entity.Reservation;
import com.hotel.management.enums.ReservationStatus;
import com.hotel.management.service.ReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ReservationController {

    private final ReservationService reservationService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Reservation>>> getAllReservations() {
        return ResponseEntity.ok(ApiResponse.success(reservationService.findAll()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Reservation>> getReservationById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(reservationService.findById(id)));
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<ApiResponse<List<Reservation>>> getReservationsByStatus(@PathVariable ReservationStatus status) {
        return ResponseEntity.ok(ApiResponse.success(reservationService.findByStatus(status)));
    }

    @GetMapping("/guest/{guestId}")
    public ResponseEntity<ApiResponse<List<Reservation>>> getReservationsByGuest(@PathVariable Long guestId) {
        return ResponseEntity.ok(ApiResponse.success(reservationService.findByGuestId(guestId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Reservation>> createReservation(@Valid @RequestBody ReservationRequest request) {
        return ResponseEntity.ok(ApiResponse.success("预订创建成功", reservationService.create(request)));
    }

    @PostMapping("/{id}/checkin")
    public ResponseEntity<ApiResponse<Reservation>> checkIn(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("入住办理成功", reservationService.checkIn(id)));
    }

    @PostMapping("/{id}/checkout")
    public ResponseEntity<ApiResponse<Reservation>> checkOut(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("退房办理成功", reservationService.checkOut(id)));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<Reservation>> cancelReservation(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("预订已取消", reservationService.cancel(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Reservation>> updateReservation(
            @PathVariable Long id,
            @Valid @RequestBody ReservationRequest request) {
        return ResponseEntity.ok(ApiResponse.success("预订更新成功", reservationService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteReservation(@PathVariable Long id) {
        reservationService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("预订删除成功", null));
    }
}