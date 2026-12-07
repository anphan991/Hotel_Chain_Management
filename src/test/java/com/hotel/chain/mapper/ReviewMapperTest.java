package com.hotel.chain.mapper;

import com.hotel.chain.dto.response.AdminReviewRowDTO;
import com.hotel.chain.dto.response.ReviewDTO;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.Review;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.entity.enums.VipRank;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ReviewMapperTest {

    private final ReviewMapper mapper = new ReviewMapper();

    private Review sampleReview() {
        HotelBranch branch = HotelBranch.builder().branchName("UTEHotel Heritage Hà Nội").build();
        branch.setId(3L);
        RoomType roomType = RoomType.builder().typeName("Deluxe").branch(branch).build();
        roomType.setId(5L);
        Customer customer = Customer.builder().fullName("Hoàng Văn Khách").email("khach@example.com")
            .vipRank(VipRank.GOLD).build();
        Booking booking = Booking.builder().bookingCode("BK-001").build();
        booking.setId(9L);
        return Review.builder()
            .id(7L)
            .booking(booking)
            .customer(customer)
            .roomType(roomType)
            .ratingStars(5)
            .commentText("Tuyệt vời")
            .imageUrls(" https://a.jpg , https://b.jpg ")
            .status("APPROVED")
            .createdAt(LocalDateTime.of(2026, 11, 1, 9, 0))
            .build();
    }

    @Test
    void toReviewDtoMapsAllFields() {
        ReviewDTO dto = mapper.toReviewDto(sampleReview());

        assertThat(dto.getId()).isEqualTo(7L);
        assertThat(dto.getBookingId()).isEqualTo(9L);
        assertThat(dto.getBookingCode()).isEqualTo("BK-001");
        assertThat(dto.getRoomTypeId()).isEqualTo(5L);
        assertThat(dto.getRoomTypeName()).isEqualTo("Deluxe");
        assertThat(dto.getCustomerName()).isEqualTo("Hoàng Văn Khách");
        assertThat(dto.getCustomerInitials()).isEqualTo("HK");
        assertThat(dto.getCustomerVipRank()).isEqualTo("GOLD");
        assertThat(dto.getCustomerVipLabel()).isEqualTo(VipRank.GOLD.getDisplayName());
        assertThat(dto.getStatus()).isEqualTo("APPROVED");
        assertThat(dto.getStatusLabel()).isEqualTo("Đã hiển thị công khai");
        assertThat(dto.getImageUrls()).containsExactly("https://a.jpg", "https://b.jpg");
    }

    @Test
    void toModerationRowMapsBranchAndCustomer() {
        AdminReviewRowDTO row = mapper.toModerationRow(sampleReview());

        assertThat(row.getId()).isEqualTo(7L);
        assertThat(row.getCustomerName()).isEqualTo("Hoàng Văn Khách");
        assertThat(row.getCustomerEmail()).isEqualTo("khach@example.com");
        assertThat(row.getBranchId()).isEqualTo(3L);
        assertThat(row.getBranchName()).isEqualTo("UTEHotel Heritage Hà Nội");
        assertThat(row.getRoomTypeName()).isEqualTo("Deluxe");
        assertThat(row.getImageUrls()).containsExactly("https://a.jpg", "https://b.jpg");
        assertThat(row.getStatusLabel()).isEqualTo("Đã hiển thị công khai");
    }

    @Test
    void defaultsWhenCustomerAndImagesMissing() {
        Review review = Review.builder()
            .id(1L)
            .ratingStars(4)
            .status("PENDING")
            .imageUrls(null)
            .build();

        ReviewDTO dto = mapper.toReviewDto(review);

        assertThat(dto.getCustomerName()).isEqualTo("Khách lưu trú");
        assertThat(dto.getCustomerInitials()).isEqualTo("KT");
        assertThat(dto.getCustomerVipRank()).isEqualTo("STANDARD");
        assertThat(dto.getStatusLabel()).isEqualTo("Đang chờ Admin duyệt");
        assertThat(dto.getImageUrls()).isEmpty();
        assertThat(dto.getBookingId()).isNull();
        assertThat(dto.getRoomTypeId()).isNull();
    }
}
