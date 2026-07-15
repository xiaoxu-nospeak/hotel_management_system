package com.hotel.management.controller;

import com.hotel.management.dto.ApiResponse;
import com.hotel.management.dto.PageResult;
import com.hotel.management.dto.ReviewRequest;
import com.hotel.management.entity.Review;
import com.hotel.management.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResult<Review>>> getReviews(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Boolean resolved) {
        return ResponseEntity.ok(ApiResponse.success(
                reviewService.findPage(page, size, type, category, resolved)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Review>> getReviewById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.findById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Review>> createReview(@Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.ok(ApiResponse.success("评价创建成功", reviewService.create(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Review>> updateReview(
            @PathVariable Long id, @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.ok(ApiResponse.success("评价更新成功", reviewService.update(id, request)));
    }

    @PostMapping("/{id}/reply")
    public ResponseEntity<ApiResponse<Review>> replyReview(
            @PathVariable Long id,
            @RequestParam String replyContent,
            @RequestParam String handledBy) {
        return ResponseEntity.ok(ApiResponse.success("回复成功", reviewService.reply(id, replyContent, handledBy)));
    }

    @PostMapping("/{id}/resolve")
    public ResponseEntity<ApiResponse<Review>> resolveReview(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("已标记为已解决", reviewService.resolve(id)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteReview(@PathVariable Long id) {
        reviewService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("评价已删除", null));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStats(
            @RequestParam(defaultValue = "30") int days) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.getStats(days)));
    }
}
