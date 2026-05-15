package com.hotel.management.controller;

import com.hotel.management.dto.ApiResponse;
import com.hotel.management.dto.RoomRequest;
import com.hotel.management.entity.Room;
import com.hotel.management.enums.RoomStatus;
import com.hotel.management.service.RoomService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class RoomController {

    private final RoomService roomService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Room>>> getAllRooms() {
        return ResponseEntity.ok(ApiResponse.success(roomService.findAll()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Room>> getRoomById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(roomService.findById(id)));
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<ApiResponse<List<Room>>> getRoomsByStatus(@PathVariable RoomStatus status) {
        return ResponseEntity.ok(ApiResponse.success(roomService.findByStatus(status)));
    }

    @GetMapping("/type/{roomType}")
    public ResponseEntity<ApiResponse<List<Room>>> getRoomsByType(@PathVariable String roomType) {
        return ResponseEntity.ok(ApiResponse.success(roomService.findByType(roomType)));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<List<Object[]>>> getRoomStats() {
        return ResponseEntity.ok(ApiResponse.success(roomService.getRoomStatusStats()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Room>> createRoom(@Valid @RequestBody RoomRequest request) {
        return ResponseEntity.ok(ApiResponse.success("房间创建成功", roomService.create(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Room>> updateRoom(@PathVariable Long id, @Valid @RequestBody RoomRequest request) {
        return ResponseEntity.ok(ApiResponse.success("房间更新成功", roomService.update(id, request)));
    }

    @PostMapping("/{id}/status")
    public ResponseEntity<ApiResponse<Room>> updateRoomStatus(
            @PathVariable Long id,
            @RequestParam("status") RoomStatus status) {
        return ResponseEntity.ok(ApiResponse.success("状态更新成功", roomService.updateStatus(id, status)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteRoom(@PathVariable Long id) {
        roomService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("房间删除成功", null));
    }
}
