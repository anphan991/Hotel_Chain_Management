package com.hotel.chain.service;

import com.hotel.chain.dto.response.AdminReviewRowDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * UC28 / ADM06 - Kiểm duyệt đánh giá của khách hàng toàn chuỗi.
 */
public interface ReviewModerationService {

    /**
     * Danh sách đánh giá có phân trang, lọc theo trạng thái, chi nhánh, số sao và từ khóa
     * (tên khách, email hoặc nội dung nhận xét).
     */
    Page<AdminReviewRowDTO> searchReviews(
        String status,
        Long branchId,
        Integer rating,
        String keyword,
        Pageable pageable
    );

    /**
     * Admin cập nhật trạng thái hiển thị của một đánh giá.
     *
     * @throws com.hotel.chain.exception.ResourceNotFoundException khi không tìm thấy đánh giá
     * @throws IllegalArgumentException khi trạng thái không thuộc {@code ReviewStatus}
     */
    AdminReviewRowDTO updateStatus(Long reviewId, String newStatus);

    /**
     * Số lượng đánh giá đang ở một trạng thái, dùng cho badge trên các tab lọc.
     */
    long countByStatus(String status);
}
