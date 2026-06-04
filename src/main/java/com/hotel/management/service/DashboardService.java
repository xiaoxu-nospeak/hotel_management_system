package com.hotel.management.service;

import com.hotel.management.dto.DashboardStats;
import com.hotel.management.repository.GuestRepository;
import com.hotel.management.repository.LedgerRepository;
import com.hotel.management.repository.ReservationRepository;
import com.hotel.management.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final RoomRepository roomRepository;
    private final ReservationRepository reservationRepository;
    private final GuestRepository guestRepository;
    private final LedgerRepository ledgerRepository;

    public DashboardStats getStats() {
        DashboardStats stats = new DashboardStats();

        long totalRooms = roomRepository.count();
        long availableRooms = roomRepository.countAvailableRooms();
        long occupiedRooms = roomRepository.countOccupiedRooms();

        stats.setTotalRooms(totalRooms);
        stats.setAvailableRooms(availableRooms);
        stats.setOccupiedRooms(occupiedRooms);
        stats.setOccupiedRate(totalRooms > 0 ? Math.round((double) occupiedRooms / totalRooms * 100) : 0);

        // 今日营收 = 客房收入 + 其他收入
        BigDecimal roomRevenue = reservationRepository.sumTodayRevenue();
        BigDecimal otherRevenue = ledgerRepository.sumTodayNonRoomRevenue(LocalDate.now());
        stats.setTodayRevenue(
                (roomRevenue != null ? roomRevenue : BigDecimal.ZERO)
                        .add(otherRevenue != null ? otherRevenue : BigDecimal.ZERO)
        );

        Long todayReservations = reservationRepository.countTodayReservations();
        stats.setTodayReservations(todayReservations != null ? todayReservations : 0L);

        Long totalGuests = guestRepository.countTotalGuests();
        stats.setTotalGuests(totalGuests != null ? totalGuests : 0L);

        Long checkedInToday = reservationRepository.countCheckedInToday();
        stats.setCheckedInToday(checkedInToday != null ? checkedInToday : 0L);

        return stats;
    }
}