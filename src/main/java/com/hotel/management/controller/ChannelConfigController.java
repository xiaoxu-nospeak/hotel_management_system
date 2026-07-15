package com.hotel.management.controller;

import com.hotel.management.dto.ApiResponse;
import com.hotel.management.dto.ChannelConfigRequest;
import com.hotel.management.entity.ChannelConfig;
import com.hotel.management.service.ChannelConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/channels")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ChannelConfigController {

    private final ChannelConfigService channelConfigService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ChannelConfig>>> getAllChannels() {
        return ResponseEntity.ok(ApiResponse.success(channelConfigService.findAll()));
    }

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<List<ChannelConfig>>> getActiveChannels() {
        return ResponseEntity.ok(ApiResponse.success(channelConfigService.findActive()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ChannelConfig>> getChannelById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(channelConfigService.findById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ChannelConfig>> createChannel(
            @Valid @RequestBody ChannelConfigRequest request) {
        return ResponseEntity.ok(ApiResponse.success("渠道配置创建成功", channelConfigService.create(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ChannelConfig>> updateChannel(
            @PathVariable Long id, @Valid @RequestBody ChannelConfigRequest request) {
        return ResponseEntity.ok(ApiResponse.success("渠道配置更新成功", channelConfigService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteChannel(@PathVariable Long id) {
        channelConfigService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("渠道配置已删除", null));
    }
}
