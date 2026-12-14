package com.hotel.chain.dto.response;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * UC28 / ADM06 - Dòng hiển thị của một đánh giá trong màn hình kiểm duyệt của Admin.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminReviewRowDTO {
    private Long id;
    private Long bookingId;
    private String bookingCode;
    private String customerName;
    private String customerEmail;
    private Long branchId;
    private String branchName;
    private Long roomTypeId;
    private String roomTypeName;
    private Integer ratingStars;
    private String commentText;
    private List<String> imageUrls;
    private String status;
    private String statusLabel;
    private LocalDateTime createdAt;
}
