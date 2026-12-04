package com.hotel.chain.service;

import com.hotel.chain.dto.request.WalkInBookingRequest;
import com.hotel.chain.dto.response.AvailableRoomDTO;
import com.hotel.chain.dto.response.ReceptionBookingDTO;
import com.hotel.chain.dto.response.ReceptionDashboardDTO;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.enums.BookingStatus;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Operations for the reception dashboard, bookings, and walk-in guests. */
public interface FrontOfficeService {
    String getBranchName(Long branchId);

    ReceptionDashboardDTO getDashboard(Long branchId);

    Page<ReceptionBookingDTO> searchBookings(Long branchId, LocalDate arrivalDate,
                                              BookingStatus status, String keyword, int page, int size);

    List<AvailableRoomDTO> findAvailableRooms(Long branchId, LocalDate checkIn, LocalDate checkOut);

    String createWalkInBooking(Long branchId, Long staffAccountId, WalkInBookingRequest request);

    Booking applyServiceCreditAndCompleteStay(Long bookingId, BigDecimal additionalServiceCharge);
}
