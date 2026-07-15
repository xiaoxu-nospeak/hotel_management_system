package com.hotel.management.service;

import com.hotel.management.dto.AiAnalysisResponse;
import com.hotel.management.dto.AiAnalysisResponse.Anomaly;
import com.hotel.management.dto.AiAnalysisResponse.DataPoint;
import com.hotel.management.entity.DailyOperationStat;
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
 * AI 分析服务 — 混合模式：本地规则引擎 + 可选 LLM API 接口
 *
 * 核心能力：
 * 1. 智能问答：解析自然语言问题，查询数据库返回答案
 * 2. 运营报告：聚合多维数据生成周报/月报
 * 3. 异常检测：基于规则引擎识别运营异常
 * 4. 经营建议：基于数据分析给出可操作建议
 *
 * LLM 扩展点：调用 analyzeWithLlm() 方法可接入外部 LLM API
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AiAnalysisService {

    private final DailyOperationStatRepository dailyStatRepository;
    private final ChannelStatRepository channelStatRepository;
    private final RoomTypeStatRepository roomTypeStatRepository;
    private final ReservationRepository reservationRepository;
    private final RoomRepository roomRepository;
    private final GuestRepository guestRepository;
    private final ReviewRepository reviewRepository;
    private final CleaningTaskRepository cleaningTaskRepository;
    private final LedgerRepository ledgerRepository;

    // ==================== 1. 智能问答 ====================

    public AiAnalysisResponse chat(String question) {
        if (question == null || question.isBlank()) {
            return AiAnalysisResponse.error("请输入您的问题");
        }

        String q = question.trim().toLowerCase();
        LocalDate today = LocalDate.now();

        // 关键词匹配路由
        if (containsAny(q, "营收", "收入", "revenue", "营业额")) {
            return answerRevenueQuestion(q, today);
        } else if (containsAny(q, "入住率", "出租率", "occupancy", "开房率")) {
            return answerOccupancyQuestion(q, today);
        } else if (containsAny(q, "渠道", "channel", "携程", "美团", "飞猪", "ota", "来源")) {
            return answerChannelQuestion(q, today);
        } else if (containsAny(q, "房型", "房间类型", "room type", "哪种房")) {
            return answerRoomTypeQuestion(q, today);
        } else if (containsAny(q, "评价", "评分", "review", "rating", "口碑", "差评", "好评")) {
            return answerReviewQuestion(q, today);
        } else if (containsAny(q, "客户", "客人", "会员", "guest", "member")) {
            return answerGuestQuestion(q, today);
        } else if (containsAny(q, "预订", "订单", "reservation", "booking", "取消")) {
            return answerReservationQuestion(q, today);
        } else if (containsAny(q, "清洁", "打扫", "cleaning", "客房服务")) {
            return answerCleaningQuestion(q, today);
        } else if (containsAny(q, "adr", "房价", "均价", "平均房价")) {
            return answerAdrQuestion(q, today);
        } else if (containsAny(q, "对比", "比较", "compare", "趋势", "变化")) {
            return answerComparisonQuestion(q, today);
        }

        // 兜底：尝试 LLM（如已配置），否则返回友好提示
        return tryLlmOrFallback(question);
    }

    // ==================== 2. 运营报告生成 ====================

    public AiAnalysisResponse generateReport(String period) {
        LocalDate today = LocalDate.now();
        LocalDate start;
        String periodLabel;

        switch (period != null ? period : "week") {
            case "month":
                start = today.minusDays(30);
                periodLabel = "近 30 天";
                break;
            case "quarter":
                start = today.minusDays(90);
                periodLabel = "近 90 天";
                break;
            default:
                start = today.minusDays(7);
                periodLabel = "近 7 天";
                break;
        }

        // === 聚合数据 ===
        List<DailyOperationStat> dailyStats = dailyStatRepository.findByStatDateBetweenOrderByStatDateAsc(start, today);
        BigDecimal totalRevenue = dailyStatRepository.sumRevenueByDateRange(start, today);
        BigDecimal avgOccupancy = dailyStatRepository.avgOccupancyRateByDateRange(start, today);
        BigDecimal avgAdr = dailyStatRepository.avgAdrByDateRange(start, today);

        // 渠道数据
        List<Object[]> channelData = channelStatRepository.sumByChannelInRange(start, today);

        // 房型数据
        List<Object[]> roomTypeData = roomTypeStatRepository.sumByRoomTypeInRange(start, today);

        // 评价数据
        BigDecimal avgRating = reviewRepository.avgRatingInRange(start, today);
        Long unresolvedReviews = reviewRepository.countUnresolved();

        // === 生成报告文本 ===
        StringBuilder report = new StringBuilder();
        report.append(String.format("## %s运营报告（%s ~ %s）\n\n", periodLabel, start, today));

        // 核心指标
        report.append("### 核心指标\n");
        report.append(String.format("- **总营收**：¥%s\n", fmt(totalRevenue)));
        report.append(String.format("- **平均入住率**：%s%%\n", fmt(avgOccupancy)));
        report.append(String.format("- **平均 ADR**：¥%s\n", fmt(avgAdr)));
        report.append(String.format("- **日均营收**：¥%s\n", fmt(dailyStats.isEmpty() ? BigDecimal.ZERO : totalRevenue.divide(BigDecimal.valueOf(dailyStats.size()), 0, RoundingMode.HALF_UP))));
        report.append("\n");

        // 渠道分析
        if (!channelData.isEmpty()) {
            report.append("### 渠道表现\n");
            String topChannel = null;
            BigDecimal topRevenue = BigDecimal.ZERO;
            for (Object[] row : channelData) {
                String ch = mapChannelName((String) row[0]);
                BigDecimal rev = toBigDecimal(row[3]);
                long bookings = row[1] != null ? ((Number) row[1]).longValue() : 0;
                report.append(String.format("- **%s**：%d 笔预订，营收 ¥%s\n", ch, bookings, fmt(rev)));
                if (rev.compareTo(topRevenue) > 0) {
                    topRevenue = rev;
                    topChannel = ch;
                }
            }
            if (topChannel != null) {
                report.append(String.format("\n> 营收冠军：**%s**（¥%s）\n", topChannel, fmt(topRevenue)));
            }
            report.append("\n");
        }

        // 房型分析
        if (!roomTypeData.isEmpty()) {
            report.append("### 房型表现\n");
            for (Object[] row : roomTypeData) {
                String type = (String) row[0];
                BigDecimal rev = toBigDecimal(row[2]);
                BigDecimal occ = toBigDecimal(row[3]);
                report.append(String.format("- **%s**：营收 ¥%s，平均入住率 %s%%\n", type, fmt(rev), fmt(occ)));
            }
            report.append("\n");
        }

        // 服务质量
        report.append("### 服务质量\n");
        report.append(String.format("- **平均评分**：%s / 5.0\n", fmt(avgRating)));
        report.append(String.format("- **待处理评价**：%d 条\n", unresolvedReviews != null ? unresolvedReviews : 0));
        report.append("\n");

        // 趋势判断
        if (dailyStats.size() >= 4) {
            report.append("### 趋势分析\n");
            int mid = dailyStats.size() / 2;
            BigDecimal firstHalf = dailyStats.subList(0, mid).stream()
                    .map(DailyOperationStat::getTotalRevenue).filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal secondHalf = dailyStats.subList(mid, dailyStats.size()).stream()
                    .map(DailyOperationStat::getTotalRevenue).filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            if (secondHalf.compareTo(firstHalf) > 0 && firstHalf.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal growth = secondHalf.subtract(firstHalf).multiply(BigDecimal.valueOf(100)).divide(firstHalf, 1, RoundingMode.HALF_UP);
                report.append(String.format("营收呈**上升**趋势，后半段较前半段增长 %s%%。\n", growth));
            } else if (firstHalf.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal decline = firstHalf.subtract(secondHalf).multiply(BigDecimal.valueOf(100)).divide(firstHalf, 1, RoundingMode.HALF_UP);
                report.append(String.format("营收呈**下降**趋势，后半段较前半段下降 %s%%。\n", decline));
            }

            // 入住率趋势
            BigDecimal firstHalfOcc = BigDecimal.ZERO;
            BigDecimal secondHalfOcc = BigDecimal.ZERO;
            for (int i = 0; i < dailyStats.size(); i++) {
                BigDecimal occ = dailyStats.get(i).getOccupancyRate();
                if (occ != null) {
                    if (i < mid) firstHalfOcc = firstHalfOcc.add(occ);
                    else secondHalfOcc = secondHalfOcc.add(occ);
                }
            }
            if (secondHalfOcc.compareTo(firstHalfOcc) > 0) {
                report.append("入住率整体呈**上升**趋势。\n");
            } else {
                report.append("入住率整体呈**下降**趋势。\n");
            }
        }

        // 构建图表数据
        List<DataPoint> chartData = dailyStats.stream()
                .map(s -> new DataPoint(s.getStatDate().toString(), s.getTotalRevenue(), "revenue"))
                .collect(Collectors.toList());

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("totalRevenue", totalRevenue);
        metrics.put("avgOccupancy", avgOccupancy);
        metrics.put("avgAdr", avgAdr);
        metrics.put("avgRating", avgRating);
        metrics.put("periodDays", dailyStats.size());

        return AiAnalysisResponse.report(report.toString(), chartData, metrics);
    }

    // ==================== 3. 异常检测 ====================

    public AiAnalysisResponse detectAnomalies() {
        LocalDate today = LocalDate.now();
        LocalDate last7 = today.minusDays(7);
        LocalDate last14 = today.minusDays(14);
        List<Anomaly> anomalies = new ArrayList<>();

        // --- 规则 1：入住率异常低 ---
        BigDecimal recentOcc = dailyStatRepository.avgOccupancyRateByDateRange(last7, today);
        if (recentOcc != null && recentOcc.compareTo(BigDecimal.valueOf(30)) < 0) {
            anomalies.add(new Anomaly("OCCUPANCY", "HIGH",
                    String.format("近 7 天平均入住率仅 %s%%，远低于健康水平（60%%）", fmt(recentOcc)),
                    "avgOccupancy7d", recentOcc, 60,
                    "建议推出限时特价房或会员专属折扣，快速提升入住率"));
        } else if (recentOcc != null && recentOcc.compareTo(BigDecimal.valueOf(50)) < 0) {
            anomalies.add(new Anomaly("OCCUPANCY", "MEDIUM",
                    String.format("近 7 天平均入住率 %s%%，低于目标水平", fmt(recentOcc)),
                    "avgOccupancy7d", recentOcc, 60,
                    "建议加强线上渠道推广，或与 OTA 平台合作推出限量特惠"));
        }

        // --- 规则 2：营收日环比大幅下降 ---
        List<DailyOperationStat> recentStats = dailyStatRepository.findByStatDateBetweenOrderByStatDateAsc(last7, today);
        if (recentStats.size() >= 2) {
            DailyOperationStat latest = recentStats.get(recentStats.size() - 1);
            DailyOperationStat prev = recentStats.get(recentStats.size() - 2);
            if (prev.getTotalRevenue() != null && prev.getTotalRevenue().compareTo(BigDecimal.ZERO) > 0
                    && latest.getTotalRevenue() != null) {
                BigDecimal change = latest.getTotalRevenue().subtract(prev.getTotalRevenue())
                        .multiply(BigDecimal.valueOf(100))
                        .divide(prev.getTotalRevenue(), 1, RoundingMode.HALF_UP);
                if (change.compareTo(BigDecimal.valueOf(-30)) < 0) {
                    anomalies.add(new Anomaly("REVENUE", "CRITICAL",
                            String.format("昨日营收较前日下降 %s%%，降幅异常", change.abs()),
                            "revenueDayOverDay", change, -30,
                            "请检查是否有大型团体取消、系统故障或竞争对手大促等外部因素"));
                }
            }
        }

        // --- 规则 3：取消率异常高 ---
        List<Object[]> channelStats = channelStatRepository.sumByChannelInRange(last7, today);
        for (Object[] row : channelStats) {
            String channel = (String) row[0];
            long bookings = row[1] != null ? ((Number) row[1]).longValue() : 0;
            long cancelled = row[4] != null ? ((Number) row[4]).longValue() : 0;
            if (bookings > 5 && cancelled * 100.0 / bookings > 25) {
                anomalies.add(new Anomaly("CANCEL_RATE", "HIGH",
                        String.format("渠道 %s 近 7 天取消率达 %.1f%%（%d/%d 笔），异常偏高",
                                mapChannelName(channel), cancelled * 100.0 / bookings, cancelled, bookings),
                        channel + "_cancelRate", cancelled * 100.0 / bookings, 15,
                        "建议排查该渠道的价格竞争力、取消政策设置是否合理"));
            }
        }

        // --- 规则 4：差评激增 ---
        List<Object[]> reviewTypes = reviewRepository.countByTypeInRange(last7, today);
        long negativeCount = 0;
        long totalReviews = 0;
        for (Object[] row : reviewTypes) {
            long count = ((Number) row[1]).longValue();
            totalReviews += count;
            if ("NEGATIVE".equals(String.valueOf(row[0]))) {
                negativeCount = count;
            }
        }
        if (totalReviews > 3 && negativeCount * 100.0 / totalReviews > 30) {
            anomalies.add(new Anomaly("REVIEW", "HIGH",
                    String.format("近 7 天差评占比 %.1f%%（%d/%d 条），口碑风险",
                            negativeCount * 100.0 / totalReviews, negativeCount, totalReviews),
                    "negativeReviewRate", negativeCount * 100.0 / totalReviews, 20,
                    "建议立即查看差评内容，重点关注卫生和服务质量问题，并及时回复"));
        }

        // --- 规则 5：待处理差评积压 ---
        Long unresolved = reviewRepository.countUnresolved();
        if (unresolved != null && unresolved > 10) {
            anomalies.add(new Anomaly("REVIEW", "MEDIUM",
                    String.format("有 %d 条评价尚未处理，积压过多影响口碑", unresolved),
                    "unresolvedReviews", unresolved, 10,
                    "建议安排专人每日处理评价回复，优先处理差评"));
        }

        // --- 规则 6：连续低营收 ---
        if (recentStats.size() >= 3) {
            int consecutiveLow = 0;
            BigDecimal avg7d = totalRevenueAvg(recentStats);
            for (int i = recentStats.size() - 1; i >= 0; i--) {
                DailyOperationStat s = recentStats.get(i);
                if (s.getTotalRevenue() != null && s.getTotalRevenue().compareTo(avg7d.multiply(BigDecimal.valueOf(0.5))) < 0) {
                    consecutiveLow++;
                } else {
                    break;
                }
            }
            if (consecutiveLow >= 3) {
                anomalies.add(new Anomaly("REVENUE", "CRITICAL",
                        String.format("已连续 %d 天营收远低于 7 日均值的 50%%", consecutiveLow),
                        "consecutiveLowDays", consecutiveLow, 3,
                        "建议启动紧急营销方案：限时闪购、会员积分加倍、联合周边景区推出套餐"));
            }
        }

        // 组装响应
        if (anomalies.isEmpty()) {
            return AiAnalysisResponse.answer("当前运营状态正常，未检测到明显异常。各项指标均在健康范围内。");
        }

        // 按严重程度排序
        anomalies.sort(Comparator.comparingInt(a -> severityOrder(a.getSeverity())));

        StringBuilder content = new StringBuilder();
        content.append(String.format("## 异常检测报告\n\n共发现 **%d** 项异常：\n\n", anomalies.size()));
        for (int i = 0; i < anomalies.size(); i++) {
            Anomaly a = anomalies.get(i);
            String icon = switch (a.getSeverity()) {
                case "CRITICAL" -> "🔴";
                case "HIGH" -> "🟠";
                case "MEDIUM" -> "🟡";
                default -> "🔵";
            };
            content.append(String.format("%d. %s **[%s] %s**\n   - %s\n   - 💡 %s\n\n",
                    i + 1, icon, a.getSeverity(), a.getType(), a.getDescription(), a.getSuggestion()));
        }

        AiAnalysisResponse response = new AiAnalysisResponse();
        response.setType("ANOMALY");
        response.setContent(content.toString());
        response.setSuggestions(anomalies.stream().map(Anomaly::getSuggestion).collect(Collectors.toList()));
        return response;
    }

    // ==================== 4. 经营建议 ====================

    public AiAnalysisResponse getRecommendations() {
        LocalDate today = LocalDate.now();
        LocalDate last7 = today.minusDays(7);
        List<String> recommendations = new ArrayList<>();

        // === 入住率建议 ===
        BigDecimal avgOcc = dailyStatRepository.avgOccupancyRateByDateRange(last7, today);
        if (avgOcc != null) {
            if (avgOcc.compareTo(BigDecimal.valueOf(40)) < 0) {
                recommendations.add("【定价策略】入住率低于 40%，建议对空闲房型实施动态降价，降幅 15-25%，优先在美团、携程等流量大的渠道投放。");
                recommendations.add("【促销活动】推出「连住优惠」：住 2 晚享 9 折、住 3 晚享 8 折，提升间夜数和平均住宿天数。");
            } else if (avgOcc.compareTo(BigDecimal.valueOf(80)) > 0) {
                recommendations.add("【收益优化】入住率超过 80%，当前处于高需求期。建议适度提高挂牌价 10-15%，并减少低价渠道的配额，向高佣金渠道倾斜。");
                recommendations.add("【升级销售】前台可主动推荐房型升级，利用高入住率窗口提升客单价。");
            } else {
                recommendations.add("【稳健运营】入住率处于健康区间（40-80%），建议维持当前定价策略，关注渠道结构优化。");
            }
        }

        // === 渠道建议 ===
        List<Object[]> channelData = channelStatRepository.sumByChannelInRange(last7, today);
        if (!channelData.isEmpty()) {
            // 找出表现最好和最差的渠道
            String bestChannel = null, worstChannel = null;
            BigDecimal bestRev = BigDecimal.ZERO, worstRev = null;
            for (Object[] row : channelData) {
                BigDecimal rev = toBigDecimal(row[3]);
                String ch = (String) row[0];
                if (rev.compareTo(bestRev) > 0) { bestRev = rev; bestChannel = ch; }
                if (worstRev == null || rev.compareTo(worstRev) < 0) { worstRev = rev; worstChannel = ch; }
            }
            if (bestChannel != null) {
                recommendations.add(String.format("【渠道聚焦】**%s** 是近 7 天营收最高的渠道，建议加大该渠道的资源投入和曝光量。", mapChannelName(bestChannel)));
            }
            if (worstChannel != null && worstRev != null && worstRev.compareTo(BigDecimal.ZERO) > 0) {
                recommendations.add(String.format("【渠道优化】**%s** 营收较低，建议分析原因：是曝光不足、价格不具竞争力，还是用户评价偏低？针对性改善。", mapChannelName(worstChannel)));
            }

            // 会员直销占比分析
            boolean hasMemberApp = channelData.stream().anyMatch(r -> "MEMBER_APP".equals(r[0]));
            if (!hasMemberApp) {
                recommendations.add("【会员建设】目前无会员 APP 渠道的预订记录。建议推出会员注册优惠（首单 95 折）和积分体系，提升直销占比，降低 OTA 佣金成本。");
            }
        }

        // === 服务建议 ===
        BigDecimal avgRating = reviewRepository.avgRatingInRange(last7, today);
        if (avgRating != null && avgRating.compareTo(BigDecimal.ZERO) > 0) {
            if (avgRating.compareTo(BigDecimal.valueOf(4.0)) < 0) {
                recommendations.add(String.format("【服务提升】近 7 天平均评分仅 %s 分，低于 4.0 基准线。建议重点排查卫生、前台服务和设施维护三个方面。", fmt(avgRating)));
            } else if (avgRating.compareTo(BigDecimal.valueOf(4.5)) > 0) {
                recommendations.add(String.format("【口碑优势】近 7 天平均评分 %s 分，口碑优秀。建议在官网和 OTA 页面突出展示好评内容，引导新客下单。", fmt(avgRating)));
            }
        }

        Long unresolvedReviews = reviewRepository.countUnresolved();
        if (unresolvedReviews != null && unresolvedReviews > 5) {
            recommendations.add(String.format("【评价管理】有 %d 条未处理评价。建议 24 小时内回复所有差评，48 小时内回复中性评价，展示酒店的重视态度。", unresolvedReviews));
        }

        // === 房型建议 ===
        List<Object[]> roomTypeData = roomTypeStatRepository.sumByRoomTypeInRange(last7, today);
        if (roomTypeData.size() >= 2) {
            String topType = null;
            BigDecimal topRev = BigDecimal.ZERO;
            String lowType = null;
            BigDecimal lowOcc = BigDecimal.valueOf(100);
            for (Object[] row : roomTypeData) {
                BigDecimal rev = toBigDecimal(row[2]);
                BigDecimal occ = toBigDecimal(row[3]);
                if (rev.compareTo(topRev) > 0) { topRev = rev; topType = (String) row[0]; }
                if (occ.compareTo(lowOcc) < 0) { lowOcc = occ; lowType = (String) row[0]; }
            }
            if (topType != null) {
                recommendations.add(String.format("【热门房型】**%s** 是营收最高的房型，可考虑增加该房型的房间数量或提升定价空间。", topType));
            }
            if (lowType != null && lowOcc.compareTo(BigDecimal.valueOf(40)) < 0) {
                recommendations.add(String.format("【弱势房型】**%s** 入住率仅 %s%%，建议通过打包套餐（含早餐/SPA）或限时特价方式促销。", lowType, fmt(lowOcc)));
            }
        }

        // 构建响应
        StringBuilder content = new StringBuilder();
        content.append("## AI 经营建议\n\n基于近期数据分析，为您生成以下经营建议：\n\n");
        for (int i = 0; i < recommendations.size(); i++) {
            content.append(String.format("%d. %s\n\n", i + 1, recommendations.get(i)));
        }

        AiAnalysisResponse response = new AiAnalysisResponse();
        response.setType("RECOMMENDATION");
        response.setContent(content.toString());
        response.setSuggestions(recommendations);
        return response;
    }

    // ==================== 问答子方法 ====================

    private AiAnalysisResponse answerRevenueQuestion(String q, LocalDate today) {
        LocalDate start = parseDateRange(q, today);
        BigDecimal revenue = dailyStatRepository.sumRevenueByDateRange(start, today);
        int days = (int) java.time.temporal.ChronoUnit.DAYS.between(start, today) + 1;
        BigDecimal daily = days > 0 ? revenue.divide(BigDecimal.valueOf(days), 0, RoundingMode.HALF_UP) : BigDecimal.ZERO;

        String content = String.format("从 %s 到 %s（%d 天），酒店总营收为 **¥%s**，日均营收 **¥%s**。",
                start, today, days, fmt(revenue), fmt(daily));

        AiAnalysisResponse resp = AiAnalysisResponse.answer(content);
        resp.setMetrics(Map.of("totalRevenue", revenue, "dailyAvg", daily, "days", days));
        return resp;
    }

    private AiAnalysisResponse answerOccupancyQuestion(String q, LocalDate today) {
        LocalDate start = parseDateRange(q, today);
        BigDecimal avgOcc = dailyStatRepository.avgOccupancyRateByDateRange(start, today);
        long totalRooms = roomRepository.count();

        String content = String.format("从 %s 到 %s，平均入住率为 **%s%%**（共 %d 间客房）。",
                start, today, fmt(avgOcc), totalRooms);

        if (avgOcc != null && avgOcc.compareTo(BigDecimal.valueOf(60)) < 0) {
            content += "\n\n入住率偏低，建议关注渠道推广和定价策略。";
        }

        AiAnalysisResponse resp = AiAnalysisResponse.answer(content);
        resp.setMetrics(Map.of("avgOccupancy", avgOcc != null ? avgOcc : BigDecimal.ZERO, "totalRooms", totalRooms));
        return resp;
    }

    private AiAnalysisResponse answerChannelQuestion(String q, LocalDate today) {
        LocalDate start = parseDateRange(q, today);
        List<Object[]> channelData = channelStatRepository.sumByChannelInRange(start, today);

        if (channelData.isEmpty()) {
            return AiAnalysisResponse.answer("该时间段内暂无渠道数据。请先执行数据聚合（POST /api/dashboard/aggregate）。");
        }

        StringBuilder content = new StringBuilder();
        content.append(String.format("从 %s 到 %s 的渠道分布：\n\n", start, today));

        List<DataPoint> points = new ArrayList<>();
        for (Object[] row : channelData) {
            String ch = mapChannelName((String) row[0]);
            long bookings = row[1] != null ? ((Number) row[1]).longValue() : 0;
            BigDecimal rev = toBigDecimal(row[3]);
            content.append(String.format("- **%s**：%d 笔预订，营收 ¥%s\n", ch, bookings, fmt(rev)));
            points.add(new DataPoint(ch, rev, "channel"));
        }

        AiAnalysisResponse resp = AiAnalysisResponse.answer(content.toString());
        resp.setDataPoints(points);
        return resp;
    }

    private AiAnalysisResponse answerRoomTypeQuestion(String q, LocalDate today) {
        LocalDate start = parseDateRange(q, today);
        List<Object[]> data = roomTypeStatRepository.sumByRoomTypeInRange(start, today);

        if (data.isEmpty()) {
            return AiAnalysisResponse.answer("该时间段内暂无房型数据。");
        }

        StringBuilder content = new StringBuilder();
        content.append(String.format("从 %s 到 %s 的房型表现：\n\n", start, today));
        for (Object[] row : data) {
            content.append(String.format("- **%s**：营收 ¥%s，平均入住率 %s%%\n",
                    row[0], fmt(toBigDecimal(row[2])),
                    fmt(toBigDecimal(row[3]))));
        }

        return AiAnalysisResponse.answer(content.toString());
    }

    private AiAnalysisResponse answerReviewQuestion(String q, LocalDate today) {
        LocalDate start = parseDateRange(q, today);
        BigDecimal avgRating = reviewRepository.avgRatingInRange(start, today);
        List<Object[]> byCategory = reviewRepository.countByCategoryInRange(start, today);
        Long unresolved = reviewRepository.countUnresolved();

        StringBuilder content = new StringBuilder();
        content.append(String.format("从 %s 到 %s，平均评分 **%s / 5.0**，待处理评价 **%d** 条。\n\n",
                start, today, fmt(avgRating), unresolved != null ? unresolved : 0));

        if (!byCategory.isEmpty()) {
            content.append("评价分类分布：\n");
            for (Object[] row : byCategory) {
                content.append(String.format("- %s：%d 条\n", mapCategoryName(String.valueOf(row[0])), ((Number) row[1]).longValue()));
            }
        }

        return AiAnalysisResponse.answer(content.toString());
    }

    private AiAnalysisResponse answerGuestQuestion(String q, LocalDate today) {
        Long guestCount = guestRepository.countTotalGuests();
        long totalGuests = guestCount != null ? guestCount : 0;
        long totalRooms = roomRepository.count();

        String content = String.format("当前共有 **%d** 位注册客户，酒店共 **%d** 间客房。", totalGuests, totalRooms);
        return AiAnalysisResponse.answer(content);
    }

    private AiAnalysisResponse answerReservationQuestion(String q, LocalDate today) {
        LocalDate start = parseDateRange(q, today);
        List<Object[]> channelData = channelStatRepository.sumByChannelInRange(start, today);

        long totalBookings = 0;
        long totalCancelled = 0;
        for (Object[] row : channelData) {
            totalBookings += row[1] != null ? ((Number) row[1]).longValue() : 0;
            totalCancelled += row[4] != null ? ((Number) row[4]).longValue() : 0;
        }

        double cancelRate = totalBookings > 0 ? totalCancelled * 100.0 / totalBookings : 0;
        String content = String.format("从 %s 到 %s，共 **%d** 笔预订，其中 **%d** 笔已取消（取消率 %.1f%%）。",
                start, today, totalBookings, totalCancelled, cancelRate);

        return AiAnalysisResponse.answer(content);
    }

    private AiAnalysisResponse answerCleaningQuestion(String q, LocalDate today) {
        List<Object[]> statusCounts = cleaningTaskRepository.countByStatusOnDate(today);
        Long total = cleaningTaskRepository.countTotalOnDate(today);
        Long completed = cleaningTaskRepository.countCompletedOnDate(today);

        StringBuilder content = new StringBuilder();
        content.append(String.format("今日（%s）清洁任务共 **%d** 项，已完成 **%d** 项。\n", today,
                total != null ? total : 0, completed != null ? completed : 0));

        for (Object[] row : statusCounts) {
            content.append(String.format("- %s：%d 项\n", mapTaskStatus(String.valueOf(row[0])), ((Number) row[1]).longValue()));
        }

        return AiAnalysisResponse.answer(content.toString());
    }

    private AiAnalysisResponse answerAdrQuestion(String q, LocalDate today) {
        LocalDate start = parseDateRange(q, today);
        BigDecimal adr = dailyStatRepository.avgAdrByDateRange(start, today);

        String content = String.format("从 %s 到 %s，平均每日房价（ADR）为 **¥%s**。", start, today, fmt(adr));
        return AiAnalysisResponse.answer(content);
    }

    private AiAnalysisResponse answerComparisonQuestion(String q, LocalDate today) {
        LocalDate last7 = today.minusDays(7);
        LocalDate prev7 = today.minusDays(14);

        BigDecimal rev1 = dailyStatRepository.sumRevenueByDateRange(prev7, last7);
        BigDecimal rev2 = dailyStatRepository.sumRevenueByDateRange(last7, today);
        BigDecimal occ1 = dailyStatRepository.avgOccupancyRateByDateRange(prev7, last7);
        BigDecimal occ2 = dailyStatRepository.avgOccupancyRateByDateRange(last7, today);

        String revChange = computeChange(rev1, rev2);
        String occChange = computeChange(occ1, occ2);

        String content = String.format("近两周对比（%s~%s vs %s~%s）：\n\n" +
                        "- **营收**：¥%s → ¥%s（%s）\n" +
                        "- **入住率**：%s%% → %s%%（%s）",
                prev7, last7, last7, today,
                fmt(rev1), fmt(rev2), revChange,
                fmt(occ1), fmt(occ2), occChange);

        return AiAnalysisResponse.answer(content);
    }

    // ==================== 辅助方法 ====================

    private AiAnalysisResponse tryLlmOrFallback(String question) {
        // === LLM 扩展点 ===
        // 如果配置了 LLM API（如通义千问/OpenAI），可在此调用：
        // return analyzeWithLlm(question);
        //
        // 当前返回友好提示
        return AiAnalysisResponse.answer(
                "抱歉，我暂时无法理解这个问题。您可以尝试以下类型的提问：\n\n" +
                "- 📊 营收相关：\"本周营收多少\"、\"上月日均收入\"\n" +
                "- 🏨 入住率：\"近 7 天入住率\"、\"本月出租率趋势\"\n" +
                "- 📱 渠道分析：\"哪个渠道营收最高\"、\"携程和美团的对比\"\n" +
                "- 🛏 房型：\"哪种房型最受欢迎\"\n" +
                "- ⭐ 评价：\"近期评分如何\"、\"差评有多少\"\n" +
                "- 👥 客户：\"总共有多少客户\"\n" +
                "- 🧹 清洁：\"今天清洁任务有多少\"\n" +
                "- 💰 ADR：\"平均房价是多少\"\n" +
                "- 📈 对比：\"近两周对比\""
        );
    }

    /**
     * LLM API 调用扩展点 — 可接入通义千问/OpenAI/智谱等外部 API
     * 使用时注入 RestTemplate 或 WebClient，调用外部 LLM 接口
     */
    @SuppressWarnings("unused")
    private AiAnalysisResponse analyzeWithLlm(String question) {
        // TODO: 接入 LLM API
        // 1. 构建 prompt：包含酒店运营上下文 + 用户问题
        // 2. 调用 LLM API（如 DashScope / OpenAI）
        // 3. 解析返回结果
        // 4. 如 LLM 返回了数据查询需求，执行本地查询后补充数据
        return tryLlmOrFallback(question);
    }

    private LocalDate parseDateRange(String q, LocalDate today) {
        if (containsAny(q, "本月", "这个月")) {
            return today.withDayOfMonth(1);
        } else if (containsAny(q, "上月", "上个月")) {
            return today.minusMonths(1).withDayOfMonth(1);
        } else if (containsAny(q, "30天", "一个月")) {
            return today.minusDays(30);
        } else if (containsAny(q, "14天", "两周")) {
            return today.minusDays(14);
        } else if (containsAny(q, "90天", "三个月", "季度")) {
            return today.minusDays(90);
        }
        return today.minusDays(7); // 默认近 7 天
    }

    private boolean containsAny(String text, String... keywords) {
        for (String kw : keywords) {
            if (text.contains(kw)) return true;
        }
        return false;
    }

    private String fmt(BigDecimal v) {
        if (v == null) return "0";
        return v.setScale(v.scale() > 0 ? 2 : 0, RoundingMode.HALF_UP).toPlainString();
    }

    private String mapChannelName(String code) {
        if (code == null) return "未知";
        return switch (code) {
            case "OFFLINE" -> "线下散客";
            case "MEMBER_APP" -> "会员直销";
            case "CTRIP" -> "携程";
            case "MEITUAN" -> "美团";
            case "FLIGGY" -> "飞猪";
            case "CORPORATE" -> "协议单位";
            case "OTHER_OTA" -> "其他OTA";
            default -> code;
        };
    }

    private String mapCategoryName(String code) {
        if (code == null) return "综合";
        return switch (code) {
            case "ROOM" -> "房间";
            case "SERVICE" -> "服务";
            case "FACILITY" -> "设施";
            case "FOOD" -> "餐饮";
            case "HYGIENE" -> "卫生";
            case "NOISE" -> "噪音";
            default -> "综合";
        };
    }

    private String mapTaskStatus(String status) {
        return switch (status) {
            case "PENDING" -> "待处理";
            case "IN_PROGRESS" -> "进行中";
            case "COMPLETED" -> "已完成";
            default -> status;
        };
    }

    private String computeChange(BigDecimal before, BigDecimal after) {
        if (before == null || after == null || before.compareTo(BigDecimal.ZERO) == 0) return "—";
        BigDecimal change = after.subtract(before).multiply(BigDecimal.valueOf(100)).divide(before, 1, RoundingMode.HALF_UP);
        if (change.compareTo(BigDecimal.ZERO) > 0) return "↑ +" + change + "%";
        if (change.compareTo(BigDecimal.ZERO) < 0) return "↓ " + change + "%";
        return "持平";
    }

    private BigDecimal totalRevenueAvg(List<DailyOperationStat> stats) {
        if (stats.isEmpty()) return BigDecimal.ZERO;
        BigDecimal total = stats.stream()
                .map(DailyOperationStat::getTotalRevenue)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return total.divide(BigDecimal.valueOf(stats.size()), 2, RoundingMode.HALF_UP);
    }

    private int severityOrder(String severity) {
        return switch (severity) {
            case "CRITICAL" -> 0;
            case "HIGH" -> 1;
            case "MEDIUM" -> 2;
            case "LOW" -> 3;
            default -> 4;
        };
    }
}
