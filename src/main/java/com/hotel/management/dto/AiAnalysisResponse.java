package com.hotel.management.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * AI 分析响应 DTO，支持多种分析类型
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiAnalysisResponse {

    /** 响应类型：ANSWER / REPORT / ANOMALY / RECOMMENDATION */
    private String type;

    /** 主要内容（自然语言文本） */
    private String content;

    /** 结构化数据（图表用） */
    private List<DataPoint> dataPoints;

    /** 建议列表 */
    private List<String> suggestions;

    /** 关键指标摘要 */
    private Map<String, Object> metrics;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DataPoint {
        private String label;
        private Object value;
        private String category;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Anomaly {
        private String type;       // OCCUPANCY / REVENUE / CANCEL_RATE / REVIEW / ENERGY
        private String severity;   // LOW / MEDIUM / HIGH / CRITICAL
        private String description;
        private String metric;
        private Object currentValue;
        private Object threshold;
        private String suggestion;
    }

    public static AiAnalysisResponse answer(String content) {
        AiAnalysisResponse r = new AiAnalysisResponse();
        r.setType("ANSWER");
        r.setContent(content);
        return r;
    }

    public static AiAnalysisResponse report(String content, List<DataPoint> dataPoints, Map<String, Object> metrics) {
        AiAnalysisResponse r = new AiAnalysisResponse();
        r.setType("REPORT");
        r.setContent(content);
        r.setDataPoints(dataPoints);
        r.setMetrics(metrics);
        return r;
    }

    public static AiAnalysisResponse error(String message) {
        AiAnalysisResponse r = new AiAnalysisResponse();
        r.setType("ERROR");
        r.setContent(message);
        return r;
    }
}
