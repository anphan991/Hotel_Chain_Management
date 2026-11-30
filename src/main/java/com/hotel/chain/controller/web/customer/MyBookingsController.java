package com.hotel.chain.controller.web.customer;

import com.hotel.chain.dto.response.OnlineBookingResponseDTO;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.OnlineBookingService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Locale;

/**
 * Controller trang Đơn đã đặt: hiển thị toàn bộ đơn đặt phòng của hội viên
 * và hỗ trợ tra cứu đơn trực tuyến cho khách vãng lai bằng Mã đơn + Số điện thoại.
 */
@Controller
public class MyBookingsController {

    private final OnlineBookingService onlineBookingService;

    public MyBookingsController(OnlineBookingService onlineBookingService) {
        this.onlineBookingService = onlineBookingService;
    }

    @GetMapping("/customer/bookings")
    public String redirectCustomerBookings() {
        return "redirect:/booking/my-bookings";
    }

    @GetMapping("/booking/my-bookings")
    public String showMyBookings(
        @RequestParam(value = "status", required = false, defaultValue = "ALL") String statusFilter,
        @RequestParam(value = "bookingCode", required = false) String bookingCode,
        @RequestParam(value = "phone", required = false) String phone,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        Model model
    ) {
        String normalizedFilter = StringUtils.hasText(statusFilter)
            ? statusFilter.trim().toUpperCase(Locale.ROOT)
            : "ALL";
        boolean isLoggedIn = userDetails != null;

        model.addAttribute("isLoggedIn", isLoggedIn);
        model.addAttribute("selectedStatus", normalizedFilter);
        model.addAttribute("searchCode", bookingCode != null ? bookingCode.trim() : "");
        model.addAttribute("searchPhone", phone != null ? phone.trim() : "");
        model.addAttribute("pageTitle", "Đơn đã đặt của tôi");

        if (isLoggedIn) {
            List<OnlineBookingResponseDTO> allBookings = onlineBookingService.getCustomerBookings(userDetails.getAccountId());
            List<OnlineBookingResponseDTO> filteredBookings = filterBookingsByStatus(allBookings, normalizedFilter);

            model.addAttribute("allBookingsCount", allBookings.size());
            model.addAttribute("confirmedCount", countByStatus(allBookings, BookingStatus.CONFIRMED));
            model.addAttribute("pendingCount", countByStatus(allBookings, BookingStatus.PENDING));
            model.addAttribute("activeStayCount", countByStatus(allBookings, BookingStatus.CHECKED_IN));
            model.addAttribute("completedCount", countByStatus(allBookings, BookingStatus.CHECKED_OUT));
            model.addAttribute("cancelledCount", countByStatus(allBookings, BookingStatus.CANCELLED));
            model.addAttribute("bookings", filteredBookings);
        }

        if (StringUtils.hasText(bookingCode) || StringUtils.hasText(phone)) {
            try {
                OnlineBookingResponseDTO found = onlineBookingService.lookupBookingByCodeAndPhone(bookingCode, phone);
                model.addAttribute("lookupResult", found);
            } catch (ResourceNotFoundException | IllegalArgumentException ex) {
                model.addAttribute("lookupError", ex.getMessage());
            }
        }

        return "customer/my-bookings";
    }

    private List<OnlineBookingResponseDTO> filterBookingsByStatus(
        List<OnlineBookingResponseDTO> bookings,
        String filter
    ) {
        if ("ALL".equals(filter)) {
            return bookings;
        }
        return bookings.stream()
            .filter(b -> b.getStatus() != null && filter.equalsIgnoreCase(b.getStatus().name()))
            .toList();
    }

    private long countByStatus(List<OnlineBookingResponseDTO> bookings, BookingStatus status) {
        return bookings.stream()
            .filter(b -> b.getStatus() == status)
            .count();
    }
}
