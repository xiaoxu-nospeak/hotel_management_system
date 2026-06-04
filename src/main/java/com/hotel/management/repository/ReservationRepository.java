package com.hotel.management.repository;

import com.hotel.management.entity.Reservation;
import com.hotel.management.enums.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    List<Reservation> findByStatus(ReservationStatus status);

    List<Reservation> findByGuestId(Long guestId);

    List<Reservation> findByRoomId(Long roomId);

    @Query("SELECT r FROM Reservation r WHERE r.checkInDate = :date")
    List<Reservation> findByCheckInDate(@Param("date") LocalDate date);

    @Query("SELECT r FROM Reservation r WHERE r.checkInDate BETWEEN :start AND :end")
    List<Reservation> findByDateRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT SUM(r.amount) FROM Reservation r WHERE r.status IN ('CHECKED_IN', 'CHECKED_OUT') AND r.createdAt >= CURRENT_DATE")
    BigDecimal sumTodayRevenue();

    @Query("SELECT COUNT(r) FROM Reservation r WHERE r.createdAt >= CURRENT_DATE")
    Long countTodayReservations();

    @Query("SELECT COUNT(r) FROM Reservation r WHERE r.status = 'CHECKED_IN'")
    Long countCheckedInToday();
}