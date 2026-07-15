package com.hotel.management.repository;

import com.hotel.management.entity.Reservation;
import com.hotel.management.enums.ReservationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    @Query("SELECT r FROM Reservation r WHERE r.checkOutDate = :date AND r.status IN ('CHECKED_IN', 'CHECKED_OUT')")
    List<Reservation> findCheckOutsOnDate(@Param("date") LocalDate date);

    @Query("SELECT r FROM Reservation r WHERE r.checkInDate BETWEEN :start AND :end")
    List<Reservation> findByDateRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT SUM(r.amount) FROM Reservation r WHERE r.status IN ('CHECKED_IN', 'CHECKED_OUT') AND r.createdAt >= CURRENT_DATE")
    BigDecimal sumTodayRevenue();

    @Query("SELECT COUNT(r) FROM Reservation r WHERE r.createdAt >= CURRENT_DATE")
    Long countTodayReservations();

    @Query("SELECT COUNT(r) FROM Reservation r WHERE r.checkInDate = CURRENT_DATE AND r.status = 'CHECKED_IN'")
    Long countCheckedInToday();

    // === 仪表盘扩展查询 ===

    @Query("SELECT r.channel, COUNT(r), SUM(r.amount), SUM(r.nights), SUM(CASE WHEN r.status = 'CANCELLED' THEN 1 ELSE 0 END) " +
           "FROM Reservation r WHERE r.checkInDate BETWEEN :start AND :end GROUP BY r.channel")
    List<Object[]> groupByChannelInRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT r.room.roomType, COUNT(r), SUM(r.amount), AVG(r.amount) " +
           "FROM Reservation r WHERE r.checkInDate BETWEEN :start AND :end AND r.status != 'CANCELLED' GROUP BY r.room.roomType")
    List<Object[]> groupByRoomTypeInRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT SUM(r.amount) FROM Reservation r WHERE r.checkInDate BETWEEN :start AND :end AND r.status IN ('CHECKED_IN', 'CHECKED_OUT')")
    BigDecimal sumRevenueByDateRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT COUNT(r) FROM Reservation r WHERE r.checkInDate = :date AND r.status IN ('CHECKED_IN', 'CHECKED_OUT')")
    Long countCheckInsOnDate(@Param("date") LocalDate date);

    @Query("SELECT COUNT(r) FROM Reservation r WHERE r.checkOutDate = :date AND r.status = 'CHECKED_OUT'")
    Long countCheckOutsOnDate(@Param("date") LocalDate date);

    @Query("SELECT COUNT(r) FROM Reservation r WHERE r.createdAt >= :startOfDay AND r.createdAt < :endOfDay")
    Long countNewReservationsOnDate(@Param("startOfDay") java.time.LocalDateTime startOfDay, @Param("endOfDay") java.time.LocalDateTime endOfDay);

    @Query("SELECT COUNT(r) FROM Reservation r WHERE r.status = 'CANCELLED' AND r.updatedAt >= :startOfDay AND r.updatedAt < :endOfDay")
    Long countCancelledOnDate(@Param("startOfDay") java.time.LocalDateTime startOfDay, @Param("endOfDay") java.time.LocalDateTime endOfDay);

    @Query("SELECT COALESCE(AVG(r.nights), 0) FROM Reservation r WHERE r.checkInDate BETWEEN :start AND :end AND r.status != 'CANCELLED'")
    BigDecimal avgStayNightsInRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT r FROM Reservation r WHERE r.checkInDate BETWEEN :start AND :end ORDER BY r.checkInDate")
    List<Reservation> findByCheckInDateRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT r FROM Reservation r WHERE r.status = 'CONFIRMED' AND r.checkInDate > :today ORDER BY r.checkInDate")
    List<Reservation> findUpcomingConfirmed(@Param("today") LocalDate today);

    @Query("SELECT COUNT(DISTINCT r.room.id) FROM Reservation r WHERE r.checkInDate <= :date AND r.checkOutDate > :date AND r.status IN ('CHECKED_IN', 'CONFIRMED')")
    Long countOccupiedRoomsOnDate(@Param("date") LocalDate date);

    // === 分页查询 ===

    /** 分页 + 状态筛选 + 关键词搜索(预订号/客户姓名/房间号) */
    @Query("SELECT r FROM Reservation r " +
           "WHERE (:status IS NULL OR r.status = :status) " +
           "AND (:keyword IS NULL OR :keyword = '' " +
           "     OR r.bookingNo LIKE %:keyword% " +
           "     OR r.guest.name LIKE %:keyword% " +
           "     OR r.room.roomNumber LIKE %:keyword%)")
    Page<Reservation> findByFilters(@Param("status") ReservationStatus status,
                                    @Param("keyword") String keyword,
                                    Pageable pageable);

    /** 仅状态筛选的分页 */
    Page<Reservation> findByStatus(ReservationStatus status, Pageable pageable);
}