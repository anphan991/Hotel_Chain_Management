package com.hotel.chain.dto.response;

import com.hotel.chain.entity.enums.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ReceptionBookingDTO(
    Long id,
    String bookingCode,
    String customerName,
    String customerPhone,
    String roomNumber,
    String roomTypeName,
    LocalDate checkInDate,
    LocalDate checkOutDate,
    BigDecimal depositAmount,
    BookingStatus status,
    String statusLabel,
    String statusClass,
    String vipRankLabel,
    BigDecimal serviceCreditGranted,
    Integer flexibleHoursGranted,
    String requestedPerks
) {
    public ReceptionBookingDTO(
        Long id,
        String bookingCode,
        String customerName,
        String customerPhone,
        String roomNumber,
        String roomTypeName,
        LocalDate checkInDate,
        LocalDate checkOutDate,
        BigDecimal depositAmount,
        BookingStatus status,
        String statusLabel,
        String statusClass
    ) {
        this(
            id,
            bookingCode,
            customerName,
            customerPhone,
            roomNumber,
            roomTypeName,
            checkInDate,
            checkOutDate,
            depositAmount,
            status,
            statusLabel,
            statusClass,
            "STANDARD",
            BigDecimal.ZERO,
            0,
            "Tiêu chuẩn"
        );
    }
}
