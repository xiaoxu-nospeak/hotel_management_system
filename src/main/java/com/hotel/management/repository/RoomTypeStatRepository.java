package com.hotel.management.repository;

import com.hotel.management.entity.RoomTypeStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface RoomTypeStatRepository extends JpaRepository<RoomTypeStat, Long> {

    List<RoomTypeStat> findByStatDate(LocalDate statDate);

    Optional<RoomTypeStat> findByStatDateAndRoomType(LocalDate statDate, String roomType);

    List<RoomTypeStat> findByStatDateBetweenOrderByStatDateAsc(LocalDate start, LocalDate end);

    @Query("SELECT r.roomType, SUM(r.occupiedRooms), SUM(r.revenue), AVG(r.occupancyRate) " +
           "FROM RoomTypeStat r WHERE r.statDate BETWEEN :start AND :end GROUP BY r.roomType")
    List<Object[]> sumByRoomTypeInRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT r FROM RoomTypeStat r WHERE r.statDate BETWEEN :start AND :end AND r.roomType = :roomType ORDER BY r.statDate")
    List<RoomTypeStat> findByRoomTypeAndDateRange(@Param("roomType") String roomType, @Param("start") LocalDate start, @Param("end") LocalDate end);
}
