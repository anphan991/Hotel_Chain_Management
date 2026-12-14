package com.hotel.chain.service.impl;

import com.hotel.chain.dto.response.AdminReviewRowDTO;
import com.hotel.chain.entity.Review;
import com.hotel.chain.entity.enums.ReviewStatus;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.mapper.ReviewMapper;
import com.hotel.chain.repository.ReviewRepository;
import com.hotel.chain.service.ReviewModerationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;

@Service
public class ReviewModerationServiceImpl implements ReviewModerationService {

    private final ReviewRepository reviewRepository;
    private final ReviewMapper reviewMapper;

    public ReviewModerationServiceImpl(ReviewRepository reviewRepository, ReviewMapper reviewMapper) {
        this.reviewRepository = reviewRepository;
        this.reviewMapper = reviewMapper;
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
            .map(reviewMapper::toModerationRow)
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
        return reviewMapper.toModerationRow(review);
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
}
