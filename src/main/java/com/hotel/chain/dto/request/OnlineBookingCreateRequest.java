package com.hotel.chain.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Request tạo đơn đặt phòng trực tuyến (POST /api/bookings/create).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OnlineBookingCreateRequest {

    private String holdSessionId;

    private String existingBookingCode;

    private List<String> activeBookingCodes;

    @NotNull(message = "Thiếu thông tin chi nhánh")
    private Long branchId;

    @NotNull(message = "Thiếu thông tin hạng phòng")
    private Long roomTypeId;

    @NotNull(message = "Vui lòng chọn số lượng phòng")
    @Min(value = 1, message = "Số lượng phòng tối thiểu là 1")
    @Builder.Default
    private Integer quantity = 1;

    @Min(value = 1, message = "Số khách tối thiểu là 1")
    @Builder.Default
    private Integer numGuests = 2;

    @NotNull(message = "Vui lòng chọn ngày nhận phòng")
    private LocalDate checkInDate;

    @NotNull(message = "Vui lòng chọn ngày trả phòng")
    private LocalDate checkOutDate;

    @NotBlank(message = "Vui lòng nhập họ tên người nhận phòng")
    private String customerName;

    @NotBlank(message = "Vui lòng nhập email nhận xác nhận đặt phòng")
    @Email(message = "Địa chỉ email không đúng định dạng")
    private String customerEmail;

    @NotBlank(message = "Vui lòng nhập số điện thoại liên hệ")
    @Pattern(regexp = "^(\\+84|0)[0-9]{8,10}$", message = "Số điện thoại không đúng định dạng Việt Nam")
    private String customerPhone;

    @NotBlank(message = "Vui lòng nhập số CCCD hoặc Hộ chiếu")
    @Pattern(regexp = "^[A-Za-z0-9]{8,20}$", message = "Số CCCD hoặc Hộ chiếu phải gồm 8 đến 20 ký tự chữ hoặc số")
    private String customerIdentityCard;

    private String notes;

    @Builder.Default
    private String rateType = "STANDARD";

    @Min(value = 0, message = "Số điểm quy đổi không được âm")
    @Builder.Default
    private Integer pointsToRedeem = 0;

    @Builder.Default
    private Boolean requestFlexibleHours = false;

    @Builder.Default
    private Boolean requestFreeUpgrade = false;

    @Valid
    @Builder.Default
    private List<OnlineServiceSelectionRequest> selectedServices = new ArrayList<>();
}
