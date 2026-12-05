package com.hotel.chain.controller.api;

import com.hotel.chain.dto.common.ApiResponse;
import com.hotel.chain.dto.request.ReviewModerationRequest;
import com.hotel.chain.dto.response.AdminReviewRowDTO;
import com.hotel.chain.service.ReviewModerationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * UC28 / ADM06 - API kiểm duyệt đánh giá của khách hàng.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Chain Administration", description = "Kiểm duyệt đánh giá khách hàng (UC28 / ADM06)")
public class AdminReviewApiController {

    private final ReviewModerationService reviewModerationService;

    public AdminReviewApiController(ReviewModerationService reviewModerationService) {
        this.reviewModerationService = reviewModerationService;
    }

    @PutMapping("/reviews/{id}/status")
    @Operation(summary = "Duyệt / Ẩn đánh giá của khách (UC28 / ADM06, REQ-033)")
    public ResponseEntity<ApiResponse<AdminReviewRowDTO>> updateReviewStatus(
        @PathVariable("id") Long reviewId,
        @Valid @RequestBody ReviewModerationRequest request
    ) {
        AdminReviewRowDTO updated = reviewModerationService.updateStatus(reviewId, request.getStatus());
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật trạng thái đánh giá thành công", updated));
    }
}
