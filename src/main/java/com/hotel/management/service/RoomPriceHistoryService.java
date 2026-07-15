package com.hotel.management.service;

import com.hotel.management.dto.RoomPriceHistoryRequest;
import com.hotel.management.entity.RoomPriceHistory;
import com.hotel.management.repository.RoomPriceHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RoomPriceHistoryService {

    private final RoomPriceHistoryRepository roomPriceHistoryRepository;

    public List<RoomPriceHistory> findByFilters(String roomType, String channel, LocalDate start, LocalDate end) {
        List<RoomPriceHistory> all = roomPriceHistoryRepository.findAll();
        return all.stream()
                .filter(h -> roomType == null || roomType.isBlank() || h.getRoomType().equals(roomType))
                .filter(h -> channel == null || channel.isBlank() || h.getChannel().equals(channel))
                .filter(h -> start == null || !h.getEffectiveDate().isBefore(start))
                .filter(h -> end == null || !h.getEffectiveDate().isAfter(end))
                .toList();
    }

    @Transactional
    public RoomPriceHistory create(String roomType, String channel, BigDecimal listedPrice,
                                   LocalDate effectiveDate, String createdBy, String remark) {
        RoomPriceHistory history = new RoomPriceHistory();
        history.setRoomType(roomType);
        history.setChannel(channel);
        history.setListedPrice(listedPrice);
        history.setEffectiveDate(effectiveDate);
        history.setCreatedBy(createdBy);
        history.setRemark(remark);
        return roomPriceHistoryRepository.save(history);
    }

    @Transactional
    public RoomPriceHistory create(RoomPriceHistoryRequest request) {
        return create(request.getRoomType(), request.getChannel(), request.getListedPrice(),
                request.getEffectiveDate(), request.getCreatedBy(), request.getRemark());
    }
}
