package com.hotel.chain.repository.projection;

import java.time.LocalDate;

/**
 * Một đêm phòng (booking detail) giao với khoảng thời gian báo cáo.
 * Dùng để tính công suất phòng theo hạng phòng mà không cần native SQL.
 */
public interface BookingStayProjection {

    Long getBookingId();

    LocalDate getCheckInDate();

    LocalDate getCheckOutDate();

    Long getRoomTypeId();

    String getRoomTypeName();
}
