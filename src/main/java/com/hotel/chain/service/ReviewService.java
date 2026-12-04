package com.hotel.chain.service;

import com.hotel.chain.dto.request.ReviewCreateRequest;
import com.hotel.chain.dto.response.ReviewDTO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ReviewService {

    ReviewDTO getReviewByBookingForCustomer(Long bookingId, Long authenticatedAccountId);

    ReviewDTO submitReviewFromForm(
        Long bookingId,
        Integer ratingStars,
        String commentText,
        List<MultipartFile> images,
        Long authenticatedAccountId
    );

    ReviewDTO submitReviewFromApi(
        Long bookingId,
        ReviewCreateRequest request,
        Long authenticatedAccountId
    );
}
