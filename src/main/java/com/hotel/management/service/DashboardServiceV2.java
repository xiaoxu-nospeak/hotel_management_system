package com.hotel.management.service;

import com.hotel.management.dto.DashboardStatsV2;
import com.hotel.management.entity.DailyOperationStat;
import com.hotel.management.entity.MonthlyTarget;
import com.hotel.management.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

import static com.hotel.management.util.BigDecimalHelper.toBigDecimal;

/**
 * 增强版仪表盘服务，基于聚合表 + 实时查询混合模式
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DashboardServiceV2 {

    private final RoomRepository roomRepository;
    private final ReservationRepository reservationRepository;
    private final GuestRepository guestRepository;
    private final LedgerRepository ledgerRepository;
    private final DailyOperationStatRepository dailyStatRepository;
    private final ChannelStatRepository channelStatRepository;
    private final RoomTypeStatRepository roomTypeStatRepository;
    private final MonthlyTargetRepository monthlyTargetRepository;

    /**
     * 获取增强版仪表盘数据
     * @param days 趋势天数(7 或 30)
     */
    public DashboardStatsV2 getStatsV2(int days) {
        DashboardStatsV2 stats = new DashboardStatsV2();
        LocalDate today = LocalDate.now();

        // === 1. 基础指标（实时查询） ===
        long totalRooms = roomRepository.count();
        long availableRooms = roomRepository.countAvailableRooms();
        long occupiedRooms = roomRepository.countOccupiedRooms();

        stats.setTotalRooms(totalRooms);
        stats.setAvailableRooms(availableRooms);
        stats.setOccupiedRooms(occupiedRooms);
        stats.setOccupiedRate(totalRooms > 0 ? Math.round((double) occupiedRooms / totalRooms * 100) : 0);

        BigDecimal roomRevenue = reservationRepository.sumTodayRevenue();
        BigDecimal otherRevenue = ledgerRepository.sumTodayNonRoomRevenue(today);
        stats.setTodayRevenue(
                nz(roomRevenue).add(nz(otherRevenue))
        );

        Long todayReservations = reservationRepository.countTodayReservations();
        stats.setTodayReservations(todayReservations != null ? todayReservations : 0L);
        stats.setTotalGuests(nz(guestRepository.countTotalGuests()));
        stats.setCheckedInToday(nz(reservationRepository.countCheckedInToday()));

        // === 2. ADR & RevPAR ===
        BigDecimal todayRoomRevenue = nz(roomRevenue);
        long occupiedForAdr = Math.max(occupiedRooms, 1);
        BigDecimal adr = todayRoomRevenue.divide(BigDecimal.valueOf(occupiedForAdr), 2, RoundingMode.HALF_UP);
        BigDecimal revpar = totalRooms > 0
                ? todayRoomRevenue.divide(BigDecimal.valueOf(totalRooms), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        stats.setAdr(adr);
        stats.setRevpar(revpar);

        // === 3. 趋势数据（从聚合表查询） ===
        LocalDate trendStart = today.minusDays(days - 1);
        List<DailyOperationStat> dailyStats = dailyStatRepository.findByStatDateBetweenOrderByStatDateAsc(trendStart, today);

        // 如果聚合表无数据，则用空趋势
        stats.setRevenueTrend(buildRevenueTrend(dailyStats, trendStart, today));
        stats.setOccupancyTrend(buildOccupancyTrend(dailyStats, trendStart, today));

        // === 4. 目标完成度 ===
        YearMonth ym = YearMonth.from(today);
        monthlyTargetRepository.findByTargetYearAndTargetMonth(ym.getYear(), ym.getMonthValue())
                .ifPresent(target -> {
                    LocalDate monthStart = ym.atDay(1);
                    BigDecimal monthRevenue = dailyStatRepository.sumRevenueByDateRange(monthStart, today);
                    stats.setRevenueProgress(new DashboardStatsV2.TargetProgress(
                            nz(monthRevenue), target.getRevenueTarget(),
                            calcProgress(monthRevenue, target.getRevenueTarget())
                    ));
                    BigDecimal avgOccupancy = dailyStatRepository.avgOccupancyRateByDateRange(monthStart, today);
                    stats.setOccupancyProgress(new DashboardStatsV2.TargetProgress(
                            nz(avgOccupancy), target.getOccupancyTarget(),
                            calcProgress(avgOccupancy, target.getOccupancyTarget())
                    ));
                });

        // === 5. 渠道分布（从渠道统计表） ===
        List<Object[]> channelData = channelStatRepository.sumByChannelInRange(trendStart, today);
        BigDecimal totalChannelRevenue = channelData.stream()
                .map(row -> toBigDecimal(row[3]))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        stats.setChannelDistribution(channelData.stream().map(row -> {
            DashboardStatsV2.ChannelDistribution cd = new DashboardStatsV2.ChannelDistribution();
            cd.setChannel((String) row[0]);
            cd.setChannelName(mapChannelName((String) row[0]));
            cd.setBookingCount(((Number) row[1]).longValue());
            BigDecimal rev = toBigDecimal(row[3]);
            cd.setRevenue(rev);
            long bookingCount = ((Number) row[1]).longValue();
            cd.setAvgPrice(bookingCount > 0
                    ? rev.divide(BigDecimal.valueOf(bookingCount), 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO);
            cd.setPercentage(totalChannelRevenue.compareTo(BigDecimal.ZERO) > 0
                    ? rev.multiply(BigDecimal.valueOf(100)).divide(totalChannelRevenue, 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO);
            return cd;
        }).collect(Collectors.toList()));

        // === 6. 房型收益排行（从房型统计表） ===
        List<Object[]> roomTypeData = roomTypeStatRepository.sumByRoomTypeInRange(trendStart, today);
        stats.setRoomTypeRevenues(roomTypeData.stream().map(row -> {
            DashboardStatsV2.RoomTypeRevenue rr = new DashboardStatsV2.RoomTypeRevenue();
            rr.setRoomType((String) row[0]);
            long roomNights = row[1] != null ? ((Number) row[1]).longValue() : 0;
            rr.setRoomNights(roomNights);
            rr.setRevenue(toBigDecimal(row[2]));
            rr.setAvgPrice(roomNights > 0
                    ? toBigDecimal(row[2]).divide(BigDecimal.valueOf(roomNights), 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO);
            rr.setOccupancyRate(toBigDecimal(row[3]));
            return rr;
        }).sorted((a, b) -> b.getRevenue().compareTo(a.getRevenue()))
          .collect(Collectors.toList()));

        // === 7. 异常预警（轻量规则引擎） ===
        stats.setAlerts(generateAlerts(stats, dailyStats, today));

        return stats;
    }

    // === 私有辅助方法 ===

    private List<DashboardStatsV2.TrendPoint> buildRevenueTrend(List<DailyOperationStat> stats, LocalDate start, LocalDate end) {
        Map<LocalDate, DailyOperationStat> map = stats.stream()
                .collect(Collectors.toMap(DailyOperationStat::getStatDate, s -> s, (a, b) -> b));
        List<DashboardStatsV2.TrendPoint> points = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            DailyOperationStat stat = map.get(d);
            points.add(new DashboardStatsV2.TrendPoint(
                    d.toString(),
                    stat != null ? nz(stat.getTotalRevenue()) : BigDecimal.ZERO,
                    null
            ));
        }
        return points;
    }

    private List<DashboardStatsV2.TrendPoint> buildOccupancyTrend(List<DailyOperationStat> stats, LocalDate start, LocalDate end) {
        Map<LocalDate, DailyOperationStat> map = stats.stream()
                .collect(Collectors.toMap(DailyOperationStat::getStatDate, s -> s, (a, b) -> b));
        List<DashboardStatsV2.TrendPoint> points = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            DailyOperationStat stat = map.get(d);
            points.add(new DashboardStatsV2.TrendPoint(
                    d.toString(),
                    stat != null ? nz(stat.getOccupancyRate()) : BigDecimal.ZERO,
                    null
            ));
        }
        return points;
    }

    private List<DashboardStatsV2.Alert> generateAlerts(DashboardStatsV2 stats, List<DailyOperationStat> dailyStats, LocalDate today) {
        List<DashboardStatsV2.Alert> alerts = new ArrayList<>();

        // 入住率低于 30% 预警
        if (stats.getOccupiedRate() < 30) {
            alerts.add(new DashboardStatsV2.Alert(
                    "OCCUPANCY", "WARNING",
                    "当前入住率低于 30%，建议推出特价房或促销活动",
                    "occupancyRate",
                    BigDecimal.valueOf(stats.getOccupiedRate()),
                    BigDecimal.valueOf(30)
            ));
        }

        // 当日营收远低于 7 日均值
        if (dailyStats.size() >= 7) {
            BigDecimal recent7 = dailyStats.subList(Math.max(0, dailyStats.size() - 7), dailyStats.size())
                    .stream().map(DailyOperationStat::getTotalRevenue)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(7), 2, RoundingMode.HALF_UP);
            if (stats.getTodayRevenue().compareTo(recent7.multiply(BigDecimal.valueOf(0.5))) < 0
                    && recent7.compareTo(BigDecimal.ZERO) > 0) {
                alerts.add(new DashboardStatsV2.Alert(
                        "REVENUE", "CRITICAL",
                        "今日营收远低于近 7 日均值的 50%，请关注异常原因",
                        "todayRevenue",
                        stats.getTodayRevenue(),
                        recent7.multiply(BigDecimal.valueOf(0.5))
                ));
            }
        }

        return alerts;
    }

    private BigDecimal calcProgress(BigDecimal current, BigDecimal target) {
        if (target == null || target.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return nz(current).multiply(BigDecimal.valueOf(100)).divide(target, 2, RoundingMode.HALF_UP);
    }

    private String mapChannelName(String channelCode) {
        return switch (channelCode != null ? channelCode : "") {
            case "OFFLINE" -> "线下散客";
            case "MEMBER_APP" -> "会员直销";
            case "CTRIP" -> "携程";
            case "MEITUAN" -> "美团";
            case "FLIGGY" -> "飞猪";
            case "CORPORATE" -> "协议单位";
            case "OTHER_OTA" -> "其他OTA";
            default -> channelCode;
        };
    }

    private BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private Long nz(Long v) {
        return v != null ? v : 0L;
    }
}
