package com.hotel.management.service;

import com.hotel.management.entity.*;
import com.hotel.management.enums.BookingChannel;
import com.hotel.management.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.hotel.management.util.BigDecimalHelper.toBigDecimal;

/**
 * 数据聚合定时任务：每日凌晨计算前一天的经营数据，写入聚合表
 * 同时提供手动触发能力，用于补算历史数据
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DataAggregationService {

    private final ReservationRepository reservationRepository;
    private final RoomRepository roomRepository;
    private final LedgerRepository ledgerRepository;
    private final DailyOperationStatRepository dailyStatRepository;
    private final ChannelStatRepository channelStatRepository;
    private final RoomTypeStatRepository roomTypeStatRepository;

    /**
     * 每日凌晨 01:00 执行，聚合前一天的经营数据
     */
    @Scheduled(cron = "0 0 1 * * ?")
    @Transactional
    public void dailyAggregation() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        log.info("[数据聚合] 开始聚合 {} 的经营数据", yesterday);
        try {
            aggregateDailyOperation(yesterday);
            aggregateChannelStat(yesterday);
            aggregateRoomTypeStat(yesterday);
            log.info("[数据聚合] {} 聚合完成", yesterday);
        } catch (Exception e) {
            log.error("[数据聚合] {} 聚合失败: {}", yesterday, e.getMessage(), e);
        }
    }

    /**
     * 手动触发聚合指定日期的数据（用于补算历史或调试）
     */
    @Transactional
    public void aggregateDateRange(LocalDate start, LocalDate end) {
        log.info("[数据聚合] 手动聚合 {} ~ {}", start, end);
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            try {
                aggregateDailyOperation(d);
                aggregateChannelStat(d);
                aggregateRoomTypeStat(d);
                log.info("[数据聚合] {} 完成", d);
            } catch (Exception e) {
                log.error("[数据聚合] {} 失败: {}", d, e.getMessage(), e);
            }
        }
    }

    // ============ 每日经营统计 ============

    private void aggregateDailyOperation(LocalDate date) {
        DailyOperationStat stat = dailyStatRepository.findByStatDate(date)
                .orElseGet(() -> {
                    DailyOperationStat s = new DailyOperationStat();
                    s.setStatDate(date);
                    return s;
                });

        long totalRooms = roomRepository.count();
        // 统计当天在住的房间数（checkInDate <= date < checkOutDate 且状态为 CHECKED_IN 或 CONFIRMED）
        long occupiedRooms = reservationRepository.countOccupiedRoomsOnDate(date);
        long availableRooms = totalRooms - occupiedRooms;

        stat.setTotalRooms((int) totalRooms);
        stat.setOccupiedRooms((int) occupiedRooms);
        stat.setAvailableRooms((int) Math.max(availableRooms, 0));
        stat.setOccupancyRate(totalRooms > 0
                ? BigDecimal.valueOf(occupiedRooms * 100.0 / totalRooms).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);

        // 客房收入：当天入住的预订的 amount
        BigDecimal roomRevenue = reservationRepository.sumRevenueByDateRange(date, date);
        BigDecimal otherRevenue = ledgerRepository.sumTodayNonRoomRevenue(date);
        stat.setRoomRevenue(nz(roomRevenue));
        stat.setOtherRevenue(nz(otherRevenue));
        stat.setTotalRevenue(nz(roomRevenue).add(nz(otherRevenue)));

        // ADR = 客房收入 / 入住房间数
        stat.setAdr(occupiedRooms > 0
                ? nz(roomRevenue).divide(BigDecimal.valueOf(occupiedRooms), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);

        // RevPAR = 客房收入 / 总房间数
        stat.setRevpar(totalRooms > 0
                ? nz(roomRevenue).divide(BigDecimal.valueOf(totalRooms), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);

        // 入住/退房人数
        stat.setCheckInCount(nz(reservationRepository.countCheckInsOnDate(date)).intValue());
        stat.setCheckOutCount(nz(reservationRepository.countCheckOutsOnDate(date)).intValue());

        // 新增预订数 & 取消数
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();
        stat.setNewReservations(nz(reservationRepository.countNewReservationsOnDate(dayStart, dayEnd)).intValue());
        stat.setCancelledCount(nz(reservationRepository.countCancelledOnDate(dayStart, dayEnd)).intValue());

        // 平均住宿天数
        stat.setAvgStayNights(nz(reservationRepository.avgStayNightsInRange(date, date)));

        dailyStatRepository.save(stat);
    }

    // ============ 渠道统计 ============

    private void aggregateChannelStat(LocalDate date) {
        List<Object[]> channelData = reservationRepository.groupByChannelInRange(date, date);

        // 先查询当天所有渠道的预订总数（含取消），用于计算取消率
        Map<BookingChannel, Long> totalByChannel = reservationRepository.findByCheckInDate(date).stream()
                .collect(Collectors.groupingBy(Reservation::getChannel, Collectors.counting()));

        for (Object[] row : channelData) {
            BookingChannel channel = (BookingChannel) row[0];
            long bookingCount = ((Number) row[1]).longValue();
            BigDecimal revenue = toBigDecimal(row[2]);
            long roomNights = row[3] != null ? ((Number) row[3]).longValue() : 0;
            long cancelledCount = row[4] != null ? ((Number) row[4]).longValue() : 0;

            ChannelStat stat = channelStatRepository.findByStatDateAndChannel(date, channel.name())
                    .orElseGet(() -> {
                        ChannelStat s = new ChannelStat();
                        s.setStatDate(date);
                        s.setChannel(channel.name());
                        return s;
                    });

            stat.setBookingCount((int) bookingCount);
            stat.setRoomNights((int) roomNights);
            stat.setRevenue(nz(revenue));
            stat.setAvgPrice(bookingCount > 0
                    ? nz(revenue).divide(BigDecimal.valueOf(bookingCount), 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO);
            stat.setCancelledCount((int) cancelledCount);

            long totalForChannel = totalByChannel.getOrDefault(channel, bookingCount);
            stat.setCancelRate(totalForChannel > 0
                    ? BigDecimal.valueOf(cancelledCount * 100.0 / totalForChannel).setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO);

            channelStatRepository.save(stat);
        }
    }

    // ============ 房型统计 ============

    private void aggregateRoomTypeStat(LocalDate date) {
        List<Object[]> roomTypeData = reservationRepository.groupByRoomTypeInRange(date, date);

        // 每种房型的总房间数
        Map<String, Long> roomCountByType = roomRepository.findAll().stream()
                .collect(Collectors.groupingBy(Room::getRoomType, Collectors.counting()));

        for (Object[] row : roomTypeData) {
            String roomType = (String) row[0];
            long bookingCount = ((Number) row[1]).longValue();
            BigDecimal revenue = toBigDecimal(row[2]);
            BigDecimal avgPrice = toBigDecimal(row[3]);

            RoomTypeStat stat = roomTypeStatRepository.findByStatDateAndRoomType(date, roomType)
                    .orElseGet(() -> {
                        RoomTypeStat s = new RoomTypeStat();
                        s.setStatDate(date);
                        s.setRoomType(roomType);
                        return s;
                    });

            long totalOfType = roomCountByType.getOrDefault(roomType, 0L);
            stat.setTotalRooms((int) totalOfType);
            stat.setOccupiedRooms((int) bookingCount);
            stat.setOccupancyRate(totalOfType > 0
                    ? BigDecimal.valueOf(bookingCount * 100.0 / totalOfType).setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO);
            stat.setRevenue(nz(revenue));
            stat.setAvgPrice(nz(avgPrice));

            roomTypeStatRepository.save(stat);
        }
    }

    private BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private Long nz(Long v) {
        return v != null ? v : 0L;
    }
}
