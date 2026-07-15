package com.hotel.management.service;

import com.hotel.management.dto.RevenueSummaryResponse;
import com.hotel.management.entity.ChannelConfig;
import com.hotel.management.entity.ChannelStat;
import com.hotel.management.repository.ChannelConfigRepository;
import com.hotel.management.repository.ChannelStatRepository;
import com.hotel.management.repository.DailyOperationStatRepository;
import com.hotel.management.repository.RoomTypeStatRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.hotel.management.util.BigDecimalHelper.toBigDecimal;

@Service
@RequiredArgsConstructor
public class RevenueService {

    private final ChannelStatRepository channelStatRepository;
    private final DailyOperationStatRepository dailyOperationStatRepository;
    private final RoomTypeStatRepository roomTypeStatRepository;
    private final ChannelConfigRepository channelConfigRepository;
    private final LedgerService ledgerService;

    public RevenueSummaryResponse getSummary(LocalDate start, LocalDate end) {
        RevenueSummaryResponse resp = new RevenueSummaryResponse();

        // 总营收 from daily_operation_stat
        BigDecimal roomRev = dailyOperationStatRepository.sumRoomRevenueByDateRange(start, end);
        resp.setRoomRevenue(roomRev != null ? roomRev : BigDecimal.ZERO);

        // 其他收入 from ledger
        BigDecimal otherRev = ledgerService.sumByDateRange(start, end);
        resp.setOtherRevenue(otherRev != null ? otherRev : BigDecimal.ZERO);
        resp.setTotalRevenue(resp.getRoomRevenue().add(resp.getOtherRevenue()));

        // 渠道统计
        List<ChannelConfig> configs = channelConfigRepository.findAll();
        Map<String, BigDecimal> commissionMap = configs.stream()
                .collect(Collectors.toMap(ChannelConfig::getChannelCode,
                        c -> c.getCommissionRate() != null ? c.getCommissionRate() : BigDecimal.ZERO));

        Map<String, String> nameMap = configs.stream()
                .collect(Collectors.toMap(ChannelConfig::getChannelCode,
                        ChannelConfig::getChannelName, (a, b) -> a));

        List<Object[]> channelRows = channelStatRepository.sumByChannelInRange(start, end);
        List<RevenueSummaryResponse.ChannelStatItem> channelItems = new ArrayList<>();
        BigDecimal totalCommission = BigDecimal.ZERO;
        int channelCount = 0;

        for (Object[] row : channelRows) {
            RevenueSummaryResponse.ChannelStatItem item = new RevenueSummaryResponse.ChannelStatItem();
            String channel = (String) row[0];
            item.setChannel(channel);
            item.setChannelName(nameMap.getOrDefault(channel, mapChannelName(channel)));

            long bookingCount = ((Number) row[1]).longValue();
            long roomNights = row[2] != null ? ((Number) row[2]).longValue() : 0;
            BigDecimal revenue = toBigDecimal(row[3]);
            long cancelled = row[4] != null ? ((Number) row[4]).longValue() : 0;

            item.setBookingCount(bookingCount);
            item.setRoomNights(roomNights);
            item.setRevenue(revenue);
            item.setAvgPrice(roomNights > 0 ? revenue.divide(BigDecimal.valueOf(roomNights), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
            item.setCancelledCount(cancelled);
            item.setCancelRate(bookingCount > 0
                    ? BigDecimal.valueOf(cancelled).divide(BigDecimal.valueOf(bookingCount), 4, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO);

            BigDecimal commission = commissionMap.getOrDefault(channel, BigDecimal.ZERO);
            item.setCommissionRate(commission);
            item.setNetRevenue(revenue.multiply(BigDecimal.ONE.subtract(commission)));

            totalCommission = totalCommission.add(commission);
            channelCount++;
            channelItems.add(item);
        }
        resp.setChannelStats(channelItems);
        resp.setAvgCommissionRate(channelCount > 0
                ? totalCommission.divide(BigDecimal.valueOf(channelCount), 4, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);

        // 房型统计
        List<Object[]> roomTypeRows = roomTypeStatRepository.sumByRoomTypeInRange(start, end);
        List<RevenueSummaryResponse.RoomTypeStatItem> roomTypeItems = new ArrayList<>();
        for (Object[] row : roomTypeRows) {
            RevenueSummaryResponse.RoomTypeStatItem item = new RevenueSummaryResponse.RoomTypeStatItem();
            item.setRoomType((String) row[0]);
            long roomNights = row[1] != null ? ((Number) row[1]).longValue() : 0;
            BigDecimal revenue = toBigDecimal(row[2]);
            item.setRoomNights(roomNights);
            item.setRevenue(revenue);
            item.setAvgPrice(roomNights > 0 ? revenue.divide(BigDecimal.valueOf(roomNights), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
            item.setOccupancyRate(toBigDecimal(row[3]));
            roomTypeItems.add(item);
        }
        resp.setRoomTypeStats(roomTypeItems);

        return resp;
    }

    public List<ChannelStat> getDailyChannelStats(LocalDate start, LocalDate end) {
        return channelStatRepository.findByStatDateBetweenOrderByStatDateAsc(start, end);
    }

    private String mapChannelName(String code) {
        return switch (code) {
            case "OFFLINE" -> "线下散客";
            case "CTRIP" -> "携程";
            case "MEITUAN" -> "美团";
            case "FLIGGY" -> "飞猪";
            case "CORPORATE" -> "协议单位";
            case "MEMBER_APP" -> "会员直销";
            case "OTHER_OTA" -> "其他OTA";
            default -> code;
        };
    }
}
