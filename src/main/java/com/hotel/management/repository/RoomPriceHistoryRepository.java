package com.hotel.management.repository;

import com.hotel.management.entity.RoomPriceHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface RoomPriceHistoryRepository extends JpaRepository<RoomPriceHistory, Long> {

    @Query("SELECT r FROM RoomPriceHistory r WHERE r.roomType = :roomType AND r.channel = :channel " +
           "AND r.effectiveDate <= :date ORDER BY r.effectiveDate DESC")
    List<RoomPriceHistory> findEffectivePrice(@Param("roomType") String roomType,
                                               @Param("channel") String channel,
                                               @Param("date") LocalDate date);

    List<RoomPriceHistory> findByRoomTypeAndEffectiveDateBetweenOrderByEffectiveDateDesc(
            String roomType, LocalDate start, LocalDate end);

    List<RoomPriceHistory> findByRoomTypeAndChannelAndEffectiveDateBetween(
            String roomType, String channel, LocalDate start, LocalDate end);

    @Query("SELECT DISTINCT r.roomType FROM RoomPriceHistory r")
    List<String> findAllRoomTypes();
}
