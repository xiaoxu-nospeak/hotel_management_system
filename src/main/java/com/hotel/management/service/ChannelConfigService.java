package com.hotel.management.service;

import com.hotel.management.dto.ChannelConfigRequest;
import com.hotel.management.entity.ChannelConfig;
import com.hotel.management.repository.ChannelConfigRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ChannelConfigService {

    private final ChannelConfigRepository channelConfigRepository;

    public List<ChannelConfig> findAll() {
        return channelConfigRepository.findAll();
    }

    public List<ChannelConfig> findActive() {
        return channelConfigRepository.findByIsActiveTrueOrderBySortOrderAsc();
    }

    public ChannelConfig findById(Long id) {
        return channelConfigRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("渠道配置不存在: " + id));
    }

    @Transactional
    public ChannelConfig create(ChannelConfigRequest request) {
        // 唯一性校验
        channelConfigRepository.findByChannelCode(request.getChannelCode())
                .ifPresent(existing -> {
                    throw new IllegalArgumentException("渠道代码已存在: " + request.getChannelCode());
                });

        ChannelConfig config = new ChannelConfig();
        config.setChannelCode(request.getChannelCode());
        config.setChannelName(request.getChannelName());
        config.setCommissionRate(request.getCommissionRate() != null ? request.getCommissionRate() : java.math.BigDecimal.ZERO);
        config.setIsActive(request.getIsActive() != null ? request.getIsActive() : true);
        config.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0);
        config.setRemark(request.getRemark());
        return channelConfigRepository.save(config);
    }

    @Transactional
    public ChannelConfig update(Long id, ChannelConfigRequest request) {
        ChannelConfig config = findById(id);
        if (request.getChannelName() != null) config.setChannelName(request.getChannelName());
        if (request.getCommissionRate() != null) config.setCommissionRate(request.getCommissionRate());
        if (request.getIsActive() != null) config.setIsActive(request.getIsActive());
        if (request.getSortOrder() != null) config.setSortOrder(request.getSortOrder());
        if (request.getRemark() != null) config.setRemark(request.getRemark());
        return channelConfigRepository.save(config);
    }

    @Transactional
    public void delete(Long id) {
        channelConfigRepository.deleteById(id);
    }
}
