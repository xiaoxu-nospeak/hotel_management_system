package com.hotel.management.controller;

import com.hotel.management.dto.ApiResponse;
import com.hotel.management.dto.RoomPriceHistoryRequest;
import com.hotel.management.entity.RoomPriceHistory;
import com.hotel.management.service.RoomPriceHistoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/price-history")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class RoomPriceHistoryController {

    private final RoomPriceHistoryService roomPriceHistoryService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<RoomPriceHistory>>> getPriceHistory(
            @RequestParam(required = false) String roomType,
            @RequestParam(required = false) String channel,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(
                roomPriceHistoryService.findByFilters(roomType, channel, start, end)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<RoomPriceHistory>> createPriceHistory(
            @Valid @RequestBody RoomPriceHistoryRequest request) {
        return ResponseEntity.ok(ApiResponse.success("价格记录创建成功",
                roomPriceHistoryService.create(request)));
    }
}
