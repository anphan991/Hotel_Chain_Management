package com.hotel.chain.service.impl;

import com.hotel.chain.dto.response.AdminReviewRowDTO;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.Review;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.entity.enums.ReviewStatus;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.repository.ReviewRepository;
import com.hotel.chain.service.ReviewModerationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class ReviewModerationServiceImpl implements ReviewModerationService {

    private final ReviewRepository reviewRepository;

    public ReviewModerationServiceImpl(ReviewRepository reviewRepository) {
        this.reviewRepository = reviewRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AdminReviewRowDTO> searchReviews(
        String status,
        Long branchId,
        Integer rating,
        String keyword,
        Pageable pageable
    ) {
        String normalizedStatus = normalizeStatusFilter(status);
        String normalizedKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;

        List<AdminReviewRowDTO> filtered = reviewRepository
            .searchForModeration(normalizedStatus, branchId, rating, normalizedKeyword)
            .stream()
            .map(this::toRow)
            .toList();

        int fromIndex = Math.min((int) pageable.getOffset(), filtered.size());
        int toIndex = Math.min(fromIndex + pageable.getPageSize(), filtered.size());
        return new PageImpl<>(filtered.subList(fromIndex, toIndex), pageable, filtered.size());
    }

    @Override
    @Transactional
    public AdminReviewRowDTO updateStatus(Long reviewId, String newStatus) {
        Review review = reviewRepository.findById(reviewId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Không tìm thấy đánh giá #" + reviewId));

        ReviewStatus parsed = parseStatus(newStatus);
        if (!parsed.name().equalsIgnoreCase(review.getStatus())) {
            review.setStatus(parsed.name());
            reviewRepository.save(review);
        }
        return toRow(review);
    }

    @Override
    @Transactional(readOnly = true)
    public long countByStatus(String status) {
        String normalizedStatus = normalizeStatusFilter(status);
        return normalizedStatus == null
            ? reviewRepository.count()
            : reviewRepository.countByStatus(normalizedStatus);
    }

    private String normalizeStatusFilter(String status) {
        if (!StringUtils.hasText(status) || "ALL".equalsIgnoreCase(status.trim())) {
            return null;
        }
        try {
            return ReviewStatus.valueOf(status.trim().toUpperCase(Locale.ROOT)).name();
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private ReviewStatus parseStatus(String status) {
        if (!StringUtils.hasText(status)) {
            throw new IllegalArgumentException("Vui lòng chọn trạng thái kiểm duyệt.");
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        try {
            return ReviewStatus.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Trạng thái kiểm duyệt không hợp lệ: " + status);
        }
    }

    private AdminReviewRowDTO toRow(Review review) {
        Customer customer = review.getCustomer();
        RoomType roomType = review.getRoomType();
        HotelBranch branch = roomType != null ? roomType.getBranch() : null;
        Booking booking = review.getBooking();

        List<String> imageUrls = new ArrayList<>();
        if (StringUtils.hasText(review.getImageUrls())) {
            for (String url : review.getImageUrls().split(",")) {
                if (StringUtils.hasText(url)) {
                    imageUrls.add(url.trim());
                }
            }
        }

        return AdminReviewRowDTO.builder()
            .id(review.getId())
            .bookingId(booking != null ? booking.getId() : null)
            .bookingCode(booking != null ? booking.getBookingCode() : null)
            .customerName(customer != null && StringUtils.hasText(customer.getFullName())
                ? customer.getFullName().trim()
                : "Khách lưu trú")
            .customerEmail(customer != null ? customer.getEmail() : null)
            .branchId(branch != null ? branch.getId() : null)
            .branchName(branch != null ? branch.getBranchName() : null)
            .roomTypeId(roomType != null ? roomType.getId() : null)
            .roomTypeName(roomType != null ? roomType.getTypeName() : null)
            .ratingStars(review.getRatingStars())
            .commentText(review.getCommentText())
            .imageUrls(imageUrls)
            .status(review.getStatus())
            .statusLabel(resolveStatusLabel(review.getStatus()))
            .createdAt(review.getCreatedAt())
            .build();
    }

    private String resolveStatusLabel(String status) {
        if ("APPROVED".equalsIgnoreCase(status)) {
            return "Đã hiển thị công khai";
        }
        if ("HIDDEN".equalsIgnoreCase(status)) {
            return "Đã ẩn";
        }
        return "Đang chờ Admin duyệt";
    }
}
