package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.ReviewCreateRequest;
import com.hotel.chain.dto.response.ImageUploadResultDTO;
import com.hotel.chain.dto.response.ReviewDTO;
import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.BookingDetail;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.Review;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.ReviewStatus;
import com.hotel.chain.entity.enums.VipRank;
import com.hotel.chain.exception.FileTooLargeException;
import com.hotel.chain.exception.ImageStorageException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.exception.UnsupportedImageFormatException;
import com.hotel.chain.repository.BookingRepository;
import com.hotel.chain.repository.ReviewRepository;
import com.hotel.chain.service.ReviewService;
import com.hotel.chain.storage.CloudinaryStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Service
public class ReviewServiceImpl implements ReviewService {

    private static final int MAX_REVIEW_IMAGES = 3;
    private static final int MAX_COMMENT_LENGTH = 2000;

    private final BookingRepository bookingRepository;
    private final ReviewRepository reviewRepository;
    private final CloudinaryStorageService cloudinaryStorageService;

    @Value("${app.reviews.auto-approve:false}")
    private boolean autoApproveReviews;

    public ReviewServiceImpl(
        BookingRepository bookingRepository,
        ReviewRepository reviewRepository,
        CloudinaryStorageService cloudinaryStorageService
    ) {
        this.bookingRepository = bookingRepository;
        this.reviewRepository = reviewRepository;
        this.cloudinaryStorageService = cloudinaryStorageService;
    }

    @Override
    @Transactional(readOnly = true)
    public ReviewDTO getReviewByBookingForCustomer(Long bookingId, Long authenticatedAccountId) {
        Booking booking = requireOwnedBooking(bookingId, authenticatedAccountId);
        return reviewRepository.findByBookingId(booking.getId())
            .map(this::mapReviewToDto)
            .orElse(null);
    }

    @Override
    @Transactional
    public ReviewDTO submitReviewFromForm(
        Long bookingId,
        Integer ratingStars,
        String commentText,
        List<MultipartFile> images,
        Long authenticatedAccountId
    ) {
        Booking booking = requireOwnedBooking(bookingId, authenticatedAccountId);
        validateEligibleForNewReview(booking, ratingStars, commentText);

        List<MultipartFile> validFiles = new ArrayList<>();
        if (images != null) {
            for (MultipartFile file : images) {
                if (file != null && !file.isEmpty()) {
                    validFiles.add(file);
                }
            }
        }
        if (validFiles.size() > MAX_REVIEW_IMAGES) {
            throw new IllegalArgumentException("Chỉ được tải lên tối đa " + MAX_REVIEW_IMAGES + " ảnh trải nghiệm thực tế.");
        }

        List<String> uploadedUrls = new ArrayList<>(validFiles.size());
        for (MultipartFile file : validFiles) {
            try {
                ImageUploadResultDTO uploaded = cloudinaryStorageService.uploadImage(file, "reviews");
                uploadedUrls.add(uploaded.getImageUrl());
            } catch (FileTooLargeException | UnsupportedImageFormatException ex) {
                throw new IllegalArgumentException(ex.getMessage(), ex);
            } catch (ImageStorageException ex) {
                throw new IllegalStateException(ex.getMessage(), ex);
            }
        }

        return persistReview(booking, ratingStars, commentText.trim(), String.join(",", uploadedUrls));
    }

    @Override
    @Transactional
    public ReviewDTO submitReviewFromApi(
        Long bookingId,
        ReviewCreateRequest request,
        Long authenticatedAccountId
    ) {
        Booking booking = requireOwnedBooking(bookingId, authenticatedAccountId);
        validateEligibleForNewReview(booking, request.getRatingStars(), request.getCommentText());

        List<String> normalizedUrls = new ArrayList<>();
        if (StringUtils.hasText(request.getImageUrls())) {
            for (String raw : request.getImageUrls().split(",")) {
                if (StringUtils.hasText(raw)) {
                    normalizedUrls.add(raw.trim());
                }
            }
        }
        if (normalizedUrls.size() > MAX_REVIEW_IMAGES) {
            throw new IllegalArgumentException("Chỉ được đính kèm tối đa " + MAX_REVIEW_IMAGES + " ảnh đánh giá.");
        }

        return persistReview(
            booking,
            request.getRatingStars(),
            request.getCommentText().trim(),
            String.join(",", normalizedUrls)
        );
    }

    private Booking requireOwnedBooking(Long bookingId, Long authenticatedAccountId) {
        if (authenticatedAccountId == null) {
            throw new AccessDeniedException("Vui lòng đăng nhập để thực hiện thao tác này.");
        }
        Booking booking = bookingRepository.findDetailedById(bookingId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt phòng #" + bookingId));

        Account ownerAccount = booking.getCustomer() != null ? booking.getCustomer().getAccount() : null;
        if (ownerAccount == null || !authenticatedAccountId.equals(ownerAccount.getId())) {
            throw new AccessDeniedException("Bạn không có quyền truy cập hoặc đánh giá đơn đặt phòng này.");
        }
        return booking;
    }

    private void validateEligibleForNewReview(Booking booking, Integer ratingStars, String commentText) {
        if (booking.getStatus() != BookingStatus.CHECKED_OUT) {
            throw new IllegalStateException("Chỉ đơn đặt phòng đã hoàn tất trả phòng (CHECKED_OUT) mới có thể viết đánh giá.");
        }
        if (reviewRepository.existsByBookingId(booking.getId())) {
            throw new IllegalStateException("Đơn đặt phòng này đã được đánh giá trước đó.");
        }
        if (ratingStars == null || ratingStars < 1 || ratingStars > 5) {
            throw new IllegalArgumentException("Vui lòng chọn số sao đánh giá từ 1 đến 5.");
        }
        if (!StringUtils.hasText(commentText)) {
            throw new IllegalArgumentException("Vui lòng nhập nhận xét chi tiết trước khi gửi đánh giá.");
        }
        if (commentText.trim().length() > MAX_COMMENT_LENGTH) {
            throw new IllegalArgumentException("Nội dung nhận xét tối đa " + MAX_COMMENT_LENGTH + " ký tự.");
        }
    }

    private ReviewDTO persistReview(Booking booking, Integer ratingStars, String commentText, String imageUrls) {
        RoomType roomType = resolvePrimaryRoomType(booking);
        String initialStatus = autoApproveReviews ? ReviewStatus.APPROVED.name() : ReviewStatus.PENDING.name();

        Review saved = reviewRepository.save(Review.builder()
            .booking(booking)
            .customer(booking.getCustomer())
            .roomType(roomType)
            .ratingStars(ratingStars)
            .commentText(commentText)
            .imageUrls(StringUtils.hasText(imageUrls) ? imageUrls : null)
            .status(initialStatus)
            .build());

        return mapReviewToDto(saved);
    }

    private RoomType resolvePrimaryRoomType(Booking booking) {
        List<BookingDetail> details = booking.getBookingDetails();
        if (details != null) {
            for (BookingDetail detail : details) {
                if (!"CANCELLED".equalsIgnoreCase(detail.getStatus())
                    && detail.getRoom() != null
                    && detail.getRoom().getRoomType() != null) {
                    return detail.getRoom().getRoomType();
                }
            }
            for (BookingDetail detail : details) {
                if (detail.getRoom() != null && detail.getRoom().getRoomType() != null) {
                    return detail.getRoom().getRoomType();
                }
            }
        }
        throw new IllegalStateException("Không xác định được hạng phòng cho đơn đặt phòng này.");
    }

    private ReviewDTO mapReviewToDto(Review review) {
        Customer customer = review.getCustomer();
        String fullName = customer != null && StringUtils.hasText(customer.getFullName())
            ? customer.getFullName().trim()
            : "Khách lưu trú";
        VipRank rank = customer != null && customer.getVipRank() != null ? customer.getVipRank() : VipRank.STANDARD;
        List<String> urls = new ArrayList<>();
        if (StringUtils.hasText(review.getImageUrls())) {
            Arrays.stream(review.getImageUrls().split(","))
                .filter(StringUtils::hasText)
                .map(String::trim)
                .forEach(urls::add);
        }

        return ReviewDTO.builder()
            .id(review.getId())
            .bookingId(review.getBooking() != null ? review.getBooking().getId() : null)
            .bookingCode(review.getBooking() != null ? review.getBooking().getBookingCode() : null)
            .roomTypeId(review.getRoomType() != null ? review.getRoomType().getId() : null)
            .roomTypeName(review.getRoomType() != null ? review.getRoomType().getTypeName() : null)
            .customerName(fullName)
            .customerInitials(extractInitials(fullName))
            .customerVipRank(rank.name())
            .customerVipLabel(rank.getDisplayName())
            .ratingStars(review.getRatingStars())
            .commentText(review.getCommentText())
            .status(review.getStatus())
            .statusLabel(resolveStatusLabel(review.getStatus()))
            .imageUrls(urls)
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

    private String extractInitials(String fullName) {
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 0) {
            return "KH";
        }
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase(Locale.ROOT);
    }
}
