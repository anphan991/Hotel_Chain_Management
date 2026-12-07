package com.hotel.chain.mapper;

import com.hotel.chain.dto.response.AdminReviewRowDTO;
import com.hotel.chain.dto.response.ReviewDTO;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.Review;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.entity.enums.VipRank;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * UC15/UC28 - Mapper chuyển {@link Review} sang các DTO hiển thị
 * (đánh giá công khai & dòng kiểm duyệt của Admin).
 */
@Component
public class ReviewMapper {

    /**
     * Đánh giá hiển thị công khai / cho khách hàng (UC15, PUB05).
     */
    public ReviewDTO toReviewDto(Review review) {
        Customer customer = review.getCustomer();
        String fullName = resolveCustomerName(customer);
        VipRank rank = resolveVipRank(customer);
        Booking booking = review.getBooking();
        RoomType roomType = review.getRoomType();

        return ReviewDTO.builder()
            .id(review.getId())
            .bookingId(booking != null ? booking.getId() : null)
            .bookingCode(booking != null ? booking.getBookingCode() : null)
            .roomTypeId(roomType != null ? roomType.getId() : null)
            .roomTypeName(roomType != null ? roomType.getTypeName() : null)
            .customerName(fullName)
            .customerInitials(extractInitials(fullName))
            .customerVipRank(rank.name())
            .customerVipLabel(rank.getDisplayName())
            .ratingStars(review.getRatingStars())
            .commentText(review.getCommentText())
            .status(review.getStatus())
            .statusLabel(resolveStatusLabel(review.getStatus()))
            .imageUrls(parseImageUrls(review.getImageUrls()))
            .createdAt(review.getCreatedAt())
            .build();
    }

    /**
     * Dòng hiển thị trong màn hình kiểm duyệt của Admin (UC28 / ADM06).
     */
    public AdminReviewRowDTO toModerationRow(Review review) {
        Customer customer = review.getCustomer();
        RoomType roomType = review.getRoomType();
        HotelBranch branch = roomType != null ? roomType.getBranch() : null;
        Booking booking = review.getBooking();

        return AdminReviewRowDTO.builder()
            .id(review.getId())
            .bookingId(booking != null ? booking.getId() : null)
            .bookingCode(booking != null ? booking.getBookingCode() : null)
            .customerName(resolveCustomerName(customer))
            .customerEmail(customer != null ? customer.getEmail() : null)
            .branchId(branch != null ? branch.getId() : null)
            .branchName(branch != null ? branch.getBranchName() : null)
            .roomTypeId(roomType != null ? roomType.getId() : null)
            .roomTypeName(roomType != null ? roomType.getTypeName() : null)
            .ratingStars(review.getRatingStars())
            .commentText(review.getCommentText())
            .imageUrls(parseImageUrls(review.getImageUrls()))
            .status(review.getStatus())
            .statusLabel(resolveStatusLabel(review.getStatus()))
            .createdAt(review.getCreatedAt())
            .build();
    }

    private String resolveCustomerName(Customer customer) {
        return customer != null && StringUtils.hasText(customer.getFullName())
            ? customer.getFullName().trim()
            : "Khách lưu trú";
    }

    private VipRank resolveVipRank(Customer customer) {
        return customer != null && customer.getVipRank() != null
            ? customer.getVipRank()
            : VipRank.STANDARD;
    }

    private List<String> parseImageUrls(String rawImageUrls) {
        List<String> urls = new ArrayList<>();
        if (StringUtils.hasText(rawImageUrls)) {
            for (String url : rawImageUrls.split(",")) {
                if (StringUtils.hasText(url)) {
                    urls.add(url.trim());
                }
            }
        }
        return urls;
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
