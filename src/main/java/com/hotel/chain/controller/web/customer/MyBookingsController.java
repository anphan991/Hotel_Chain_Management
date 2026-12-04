package com.hotel.chain.controller.web.customer;

import com.hotel.chain.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Controller trang Đơn đã đặt (/booking/my-bookings): giữ tương thích cho cả hội viên
 * và khách vãng lai tra cứu đơn bằng Mã đơn + Số điện thoại.
 */
@Controller
public class MyBookingsController {

    private final CustomerBookingHistorySupport bookingHistorySupport;

    public MyBookingsController(CustomerBookingHistorySupport bookingHistorySupport) {
        this.bookingHistorySupport = bookingHistorySupport;
    }

    @GetMapping("/booking/my-bookings")
    public String showMyBookings(
        @RequestParam(value = "status", required = false, defaultValue = "ALL") String statusFilter,
        @RequestParam(value = "bookingCode", required = false) String bookingCode,
        @RequestParam(value = "phone", required = false) String phone,
        @RequestParam(value = "page", defaultValue = "0") int page,
        @RequestParam(value = "size", defaultValue = "8") int size,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        Model model
    ) {
        bookingHistorySupport.populateModel(statusFilter, bookingCode, phone, page, size, userDetails, model, "/booking/my-bookings");
        return "customer/my-bookings";
    }
}
