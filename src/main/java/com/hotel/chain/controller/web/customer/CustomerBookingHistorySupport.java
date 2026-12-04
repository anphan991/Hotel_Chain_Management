package com.hotel.chain.controller.web.customer;

import com.hotel.chain.controller.api.CustomerPortalApiController;
import com.hotel.chain.dto.response.OnlineBookingResponseDTO;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.MembershipService;
import com.hotel.chain.service.OnlineBookingService;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;

/**
 * Helper dùng chung dữ liệu lịch sử đặt phòng và huy hiệu VIP cho cả /customer/bookings và /booking/my-bookings.
 */
@Component
class CustomerBookingHistorySupport {

    private final OnlineBookingService onlineBookingService;
    private final MembershipService membershipService;

    CustomerBookingHistorySupport(
        OnlineBookingService onlineBookingService,
        MembershipService membershipService
    ) {
        this.onlineBookingService = onlineBookingService;
        this.membershipService = membershipService;
    }

    void populateModel(
        String statusFilter,
        String bookingCode,
        String phone,
        CustomUserDetails userDetails,
        Model model,
        String filterBasePath
    ) {
        String normalizedFilter = StringUtils.hasText(statusFilter)
            ? statusFilter.trim().toUpperCase(Locale.ROOT)
            : "ALL";
        boolean isLoggedIn = userDetails != null;

        model.addAttribute("isLoggedIn", isLoggedIn);
        model.addAttribute("selectedStatus", normalizedFilter);
        model.addAttribute("filterBasePath", filterBasePath);
        model.addAttribute("searchCode", bookingCode != null ? bookingCode.trim() : "");
        model.addAttribute("searchPhone", phone != null ? phone.trim() : "");
        model.addAttribute("pageTitle", "Đơn đã đặt của tôi");

        if (isLoggedIn) {
            List<OnlineBookingResponseDTO> allBookings = onlineBookingService.getCustomerBookings(userDetails.getAccountId());
            List<OnlineBookingResponseDTO> filteredBookings = allBookings.stream()
                .filter(b -> CustomerPortalApiController.matchesBookingStatusFilter(b, normalizedFilter))
                .toList();

            long confirmedCount = countByStatus(allBookings, BookingStatus.CONFIRMED);
            long pendingCount = countByStatus(allBookings, BookingStatus.PENDING);

            model.addAttribute("allBookingsCount", allBookings.size());
            model.addAttribute("upcomingCount", confirmedCount + pendingCount);
            model.addAttribute("confirmedCount", confirmedCount);
            model.addAttribute("pendingCount", pendingCount);
            model.addAttribute("activeStayCount", countByStatus(allBookings, BookingStatus.CHECKED_IN));
            model.addAttribute("completedCount", countByStatus(allBookings, BookingStatus.CHECKED_OUT));
            model.addAttribute("cancelledCount", countByStatus(allBookings, BookingStatus.CANCELLED));
            model.addAttribute("bookings", filteredBookings);
            model.addAttribute("loyalty", membershipService.getCustomerLoyaltySummary(userDetails.getAccountId()));
        }

        if (StringUtils.hasText(bookingCode) || StringUtils.hasText(phone)) {
            try {
                OnlineBookingResponseDTO found = onlineBookingService.lookupBookingByCodeAndPhone(bookingCode, phone);
                model.addAttribute("lookupResult", found);
            } catch (ResourceNotFoundException | IllegalArgumentException ex) {
                model.addAttribute("lookupError", ex.getMessage());
            }
        }
    }

    private long countByStatus(List<OnlineBookingResponseDTO> bookings, BookingStatus status) {
        return bookings.stream()
            .filter(b -> b.getStatus() == status)
            .count();
    }
}
