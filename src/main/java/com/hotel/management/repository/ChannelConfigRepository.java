package com.hotel.management.repository;

import com.hotel.management.entity.ChannelConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChannelConfigRepository extends JpaRepository<ChannelConfig, Long> {

    Optional<ChannelConfig> findByChannelCode(String channelCode);

    List<ChannelConfig> findByIsActiveTrueOrderBySortOrderAsc();

    List<ChannelConfig> findAllByOrderBySortOrderAsc();
}
