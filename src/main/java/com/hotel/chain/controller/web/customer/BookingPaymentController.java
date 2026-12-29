package com.hotel.chain.controller.web.customer;

import com.hotel.chain.service.I18nTextService;

import com.hotel.chain.dto.request.CreatePayosUrlRequest;
import com.hotel.chain.dto.response.BookingStatusResponseDTO;
import com.hotel.chain.dto.response.OnlineBookingResponseDTO;
import com.hotel.chain.dto.response.PayosPaymentResponseDTO;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.exception.RoomUnavailableException;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.security.GuestBookingAccessService;
import com.hotel.chain.service.PaymentService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * Controller màn hình thanh toán tiền cọc PayOS (BK02) và đặt phòng thành công (BK03).
 */
@Controller
@RequestMapping("/booking")
public class BookingPaymentController {

    private final PaymentService paymentService;
    private final GuestBookingAccessService guestBookingAccessService;

    public BookingPaymentController(
        PaymentService paymentService,
        GuestBookingAccessService guestBookingAccessService
    ) {
        this.paymentService = paymentService;
        this.guestBookingAccessService = guestBookingAccessService;
    }

    @GetMapping("/payment")
    public String showPaymentPage(
        @RequestParam(value = "bookingCode", required = false) String bookingCode,
        @RequestParam(value = "bookingCodes", required = false) List<String> bookingCodes,
        @RequestParam(value = "cancelled", required = false, defaultValue = "false") boolean cancelled,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        HttpServletRequest httpRequest,
        Model model
    ) {
        if (!StringUtils.hasText(bookingCode) && (bookingCodes == null || bookingCodes.isEmpty())) {
            return "redirect:/rooms";
        }

        String origin = ServletUriComponentsBuilder.fromRequestUri(httpRequest)
            .replacePath(null)
            .replaceQuery(null)
            .build()
            .toUriString();

        List<String> resolvedCodes = (bookingCodes != null && !bookingCodes.isEmpty())
            ? bookingCodes
            : List.of(bookingCode.trim());
        String primaryCode = StringUtils.hasText(bookingCode) ? bookingCode.trim() : resolvedCodes.get(0);
        String joinedCodes = String.join(",", resolvedCodes);

        String returnUrl = origin + "/booking/success?bookingCode=" + primaryCode
            + (resolvedCodes.size() > 1 ? "&bookingCodes=" + joinedCodes : "");
        String cancelUrl = origin + "/booking/payment?bookingCode=" + primaryCode
            + (resolvedCodes.size() > 1 ? "&bookingCodes=" + joinedCodes : "")
            + "&cancelled=true";

        CreatePayosUrlRequest payRequest = CreatePayosUrlRequest.builder()
            .bookingCode(primaryCode)
            .bookingCodes(resolvedCodes)
            .returnUrl(returnUrl)
            .cancelUrl(cancelUrl)
            .build();

        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        Set<String> allowedGuestBookings = guestBookingAccessService.getAllowedBookingCodes(httpRequest);
        try {
            PayosPaymentResponseDTO payment = paymentService.initiatePayosPayment(
                payRequest, accountId, allowedGuestBookings
            );
            if ("PAID".equalsIgnoreCase(payment.getStatus())) {
                return "redirect:/booking/success?bookingCode=" + primaryCode
                    + (resolvedCodes.size() > 1 ? "&bookingCodes=" + joinedCodes : "");
            }
            model.addAttribute("payment", payment);
            model.addAttribute("bookingCodesCsv", joinedCodes);
            model.addAttribute("cancelledNotice", cancelled);
            model.addAttribute("pageTitle",
                (I18nTextService.isCurrentLocaleEn() ? "VietQR Payment Confirmation - " : "Xác nhận dịch vụ VietQR - ") + primaryCode);
        } catch (RoomUnavailableException ex) {
            model.addAttribute("paymentError", ex.getMessage());
            model.addAttribute("paymentErrorKicker", "Thông báo tình trạng phòng");
            model.addAttribute("paymentErrorTitle", "Phòng vừa có thay đổi về tình trạng trống");
            model.addAttribute("paymentRequiresAuth", false);
            model.addAttribute("primaryBookingCode", primaryCode);
            model.addAttribute("bookingCodesCsv", joinedCodes);
            model.addAttribute("pageTitle",
                I18nTextService.isCurrentLocaleEn() ? "Room Availability Update" : "Cập nhật tình trạng phòng");
        } catch (IllegalStateException ex) {
            String msg = ex.getMessage() != null ? ex.getMessage() : "Không thể tiếp tục xác nhận đặt phòng.";
            boolean requiresAuth = accountId == null
                && (msg.contains("đăng nhập") || msg.contains("quyền truy cập"));
            model.addAttribute("paymentError", msg);
            model.addAttribute("paymentRequiresAuth", requiresAuth);
            model.addAttribute("paymentErrorKicker",
                requiresAuth ? "Xác thực tài khoản thành viên" : "Thông báo xác nhận đặt phòng");
            model.addAttribute("paymentErrorTitle",
                requiresAuth ? "Đơn đặt phòng này thuộc tài khoản hội viên" : "Không thể mở phiên xác nhận lúc này");
            model.addAttribute("primaryBookingCode", primaryCode);
            model.addAttribute("bookingCodesCsv", joinedCodes);
            boolean enNotice = I18nTextService.isCurrentLocaleEn();
            model.addAttribute("pageTitle", requiresAuth
                ? (enNotice ? "Sign In Required" : "Yêu cầu đăng nhập tài khoản")
                : (enNotice ? "Booking Notice" : "Thông báo đặt phòng"));
        } catch (ResourceNotFoundException ex) {
            model.addAttribute("paymentError", ex.getMessage());
            model.addAttribute("paymentErrorKicker", "Thông báo đơn đặt phòng");
            model.addAttribute("paymentErrorTitle", "Không tìm thấy thông tin đặt phòng");
            model.addAttribute("paymentRequiresAuth", false);
            model.addAttribute("primaryBookingCode", primaryCode);
            model.addAttribute("bookingCodesCsv", joinedCodes);
            model.addAttribute("pageTitle",
                I18nTextService.isCurrentLocaleEn() ? "Booking Not Found" : "Không tìm thấy đơn đặt phòng");
        }

        return "customer/payment";
    }

    @GetMapping("/success")
    public String showBookingSuccessPage(
        @RequestParam(value = "bookingCode", required = false) String bookingCode,
        @RequestParam(value = "bookingCodes", required = false) List<String> bookingCodes,
        @RequestParam(value = "orderCode", required = false) Long orderCode,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        HttpServletRequest httpRequest,
        Model model
    ) {
        if (!StringUtils.hasText(bookingCode)
            && (bookingCodes == null || bookingCodes.isEmpty())
            && orderCode == null) {
            return "redirect:/rooms";
        }

        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        Set<String> allowedGuestBookings = guestBookingAccessService.getAllowedBookingCodes(httpRequest);
        try {
            BookingStatusResponseDTO syncResult = paymentService.checkAndSyncPaymentStatus(
                bookingCode, orderCode, bookingCodes, accountId, true, allowedGuestBookings
            );
            List<OnlineBookingResponseDTO> bookings = paymentService.getBookingsForSuccessPage(
                syncResult.getBookingCode(), syncResult.getBookingCodes(), accountId, allowedGuestBookings
            );

            if (bookings.isEmpty()) {
                return "redirect:/rooms";
            }

            OnlineBookingResponseDTO primaryBooking = bookings.get(0);
            BigDecimal combinedTotal = bookings.stream()
                .map(b -> b.getTotalAmount() != null ? b.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal combinedDeposit = bookings.stream()
                .map(b -> b.getDepositAmount() != null ? b.getDepositAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal combinedRemaining = combinedTotal.subtract(combinedDeposit).max(BigDecimal.ZERO);

            model.addAttribute("primaryBooking", primaryBooking);
            model.addAttribute("bookings", bookings);
            model.addAttribute("bookingCodes", syncResult.getBookingCodes());
            model.addAttribute("combinedTotal", combinedTotal);
            model.addAttribute("combinedDeposit", combinedDeposit);
            model.addAttribute("combinedRemaining", combinedRemaining);
            model.addAttribute("isConfirmed", syncResult.isPaid());
            model.addAttribute("pageTitle",
                (I18nTextService.isCurrentLocaleEn() ? "Booking Confirmed - " : "Đặt phòng thành công - ") + primaryBooking.getBookingCode());
        } catch (ResourceNotFoundException | IllegalStateException ex) {
            model.addAttribute("successError", ex.getMessage());
            model.addAttribute("pageTitle",
                I18nTextService.isCurrentLocaleEn() ? "Booking Confirmation Details" : "Thông tin xác nhận đặt phòng");
        }

        return "customer/success";
    }
}
