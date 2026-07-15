package com.hotel.management.controller;

import com.hotel.management.dto.AiAnalysisResponse;
import com.hotel.management.dto.ApiResponse;
import com.hotel.management.service.AiAnalysisService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * AI 分析接口 — 智能问答、运营报告、异常检测、经营建议
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AiController {

    private final AiAnalysisService aiAnalysisService;

    /**
     * 智能问答 — 接受自然语言问题，返回数据分析结果
     * POST /api/ai/chat
     * Body: { "question": "本周营收多少" }
     */
    @PostMapping("/chat")
    public ResponseEntity<ApiResponse<AiAnalysisResponse>> chat(@RequestBody Map<String, String> body) {
        String question = body.get("question");
        AiAnalysisResponse result = aiAnalysisService.chat(question);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * 生成运营报告
     * GET /api/ai/report?period=week|month|quarter
     */
    @GetMapping("/report")
    public ResponseEntity<ApiResponse<AiAnalysisResponse>> generateReport(
            @RequestParam(defaultValue = "week") String period) {
        AiAnalysisResponse result = aiAnalysisService.generateReport(period);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * 异常检测 — 运行规则引擎检测当前运营异常
     * GET /api/ai/anomalies
     */
    @GetMapping("/anomalies")
    public ResponseEntity<ApiResponse<AiAnalysisResponse>> detectAnomalies() {
        AiAnalysisResponse result = aiAnalysisService.detectAnomalies();
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * 经营建议 — 基于数据分析生成可操作建议
     * GET /api/ai/recommendations
     */
    @GetMapping("/recommendations")
    public ResponseEntity<ApiResponse<AiAnalysisResponse>> getRecommendations() {
        AiAnalysisResponse result = aiAnalysisService.getRecommendations();
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
