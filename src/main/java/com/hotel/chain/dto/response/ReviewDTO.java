package com.hotel.chain.dto.response;

import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewDTO {
    private Long id;
    private Long bookingId;
    private String bookingCode;
    private Long roomTypeId;
    private String roomTypeName;
    private String customerName;
    private String customerInitials;
    private String customerVipRank;
    private String customerVipLabel;
    private Integer ratingStars;
    private String commentText;
    private String status;
    private String statusLabel;

    @Builder.Default
    private List<String> imageUrls = new ArrayList<>();

    private LocalDateTime createdAt;
}
