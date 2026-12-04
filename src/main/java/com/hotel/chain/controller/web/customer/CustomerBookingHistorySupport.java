package com.hotel.chain.controller.web.customer;

import com.hotel.chain.service.I18nTextService;

import com.hotel.chain.controller.api.CustomerPortalApiController;
import com.hotel.chain.dto.response.OnlineBookingResponseDTO;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.MembershipService;
import com.hotel.chain.service.OnlineBookingService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Helper dùng chung dữ liệu lịch sử đặt phòng phân trang và huy hiệu VIP cho cả /customer/bookings và /booking/my-bookings.
 */
@Component
public class CustomerBookingHistorySupport {

    public static final int DEFAULT_PAGE_SIZE = 8;

    private final OnlineBookingService onlineBookingService;
    private final MembershipService membershipService;

    CustomerBookingHistorySupport(
        OnlineBookingService onlineBookingService,
        MembershipService membershipService
    ) {
        this.onlineBookingService = onlineBookingService;
        this.membershipService = membershipService;
    }

    public static Page<OnlineBookingResponseDTO> sliceBookingsPage(
        List<OnlineBookingResponseDTO> filtered,
        int page,
        int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = size > 0 ? Math.min(size, 50) : DEFAULT_PAGE_SIZE;
        Pageable pageable = PageRequest.of(safePage, safeSize);
        int start = (int) pageable.getOffset();
        if (start >= filtered.size()) {
            return new PageImpl<>(Collections.emptyList(), pageable, filtered.size());
        }
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        return new PageImpl<>(filtered.subList(start, end), pageable, filtered.size());
    }

    public void populateModel(
        String statusFilter,
        String bookingCode,
        String phone,
        int page,
        int size,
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
        model.addAttribute("pageTitle",
            I18nTextService.isCurrentLocaleEn() ? "My Bookings" : "Đơn đã đặt của tôi");

        if (isLoggedIn) {
            List<OnlineBookingResponseDTO> allBookings = onlineBookingService.getCustomerBookings(userDetails.getAccountId());
            List<OnlineBookingResponseDTO> filteredBookings = allBookings.stream()
                .filter(b -> CustomerPortalApiController.matchesBookingStatusFilter(b, normalizedFilter))
                .toList();

            Page<OnlineBookingResponseDTO> bookingsPage = sliceBookingsPage(filteredBookings, page, size);
            long confirmedCount = countByStatus(allBookings, BookingStatus.CONFIRMED);
            long pendingCount = countByStatus(allBookings, BookingStatus.PENDING);

            model.addAttribute("allBookingsCount", allBookings.size());
            model.addAttribute("upcomingCount", confirmedCount + pendingCount);
            model.addAttribute("confirmedCount", confirmedCount);
            model.addAttribute("pendingCount", pendingCount);
            model.addAttribute("activeStayCount", countByStatus(allBookings, BookingStatus.CHECKED_IN));
            model.addAttribute("completedCount", countByStatus(allBookings, BookingStatus.CHECKED_OUT));
            model.addAttribute("cancelledCount", countByStatus(allBookings, BookingStatus.CANCELLED));
            model.addAttribute("bookingsPage", bookingsPage);
            model.addAttribute("bookings", bookingsPage.getContent());
            model.addAttribute("currentPage", bookingsPage.getNumber());
            model.addAttribute("totalPages", bookingsPage.getTotalPages());
            model.addAttribute("pageSize", bookingsPage.getSize());
            model.addAttribute("totalFilteredBookings", bookingsPage.getTotalElements());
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
