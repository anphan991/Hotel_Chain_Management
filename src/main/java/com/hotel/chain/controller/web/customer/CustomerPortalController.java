package com.hotel.chain.controller.web.customer;

import com.hotel.chain.service.I18nTextService;

import com.hotel.chain.controller.web.InvoicePdfHttpSupport;
import com.hotel.chain.dto.response.OnlineBookingResponseDTO;
import com.hotel.chain.dto.response.ReviewDTO;
import com.hotel.chain.dto.response.WishlistItemDTO;
import com.hotel.chain.repository.InvoiceRepository;
import com.hotel.chain.repository.PaymentRepository;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.MembershipService;
import com.hotel.chain.service.OnlineBookingService;
import com.hotel.chain.service.QrInvoiceService;
import com.hotel.chain.service.ReviewService;
import com.hotel.chain.service.WishlistService;
import com.hotel.chain.storage.CloudinaryStorageService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

/**
 * Controller Cổng khách hàng thành viên Sprint 3 (CUST01 - CUST04):
 * - /customer/bookings (CUST01)
 * - /customer/bookings/{id} (CUST02)
 * - /customer/bookings/{id}/invoice (PDF hóa đơn)
 * - /customer/wishlist (CUST03)
 * - /customer/bookings/{id}/review (CUST04)
 */
@Controller
@RequestMapping("/customer")
@PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
public class CustomerPortalController {

    private final CustomerBookingHistorySupport bookingHistorySupport;
    private final OnlineBookingService onlineBookingService;
    private final MembershipService membershipService;
    private final WishlistService wishlistService;
    private final ReviewService reviewService;
    private final CloudinaryStorageService cloudinaryStorageService;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final QrInvoiceService qrInvoiceService;

    public CustomerPortalController(
        CustomerBookingHistorySupport bookingHistorySupport,
        OnlineBookingService onlineBookingService,
        MembershipService membershipService,
        WishlistService wishlistService,
        ReviewService reviewService,
        CloudinaryStorageService cloudinaryStorageService,
        InvoiceRepository invoiceRepository,
        PaymentRepository paymentRepository,
        QrInvoiceService qrInvoiceService
    ) {
        this.bookingHistorySupport = bookingHistorySupport;
        this.onlineBookingService = onlineBookingService;
        this.membershipService = membershipService;
        this.wishlistService = wishlistService;
        this.reviewService = reviewService;
        this.cloudinaryStorageService = cloudinaryStorageService;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.qrInvoiceService = qrInvoiceService;
    }

    @GetMapping("/bookings")
    public String showCustomerBookings(
        @RequestParam(value = "status", required = false, defaultValue = "ALL") String statusFilter,
        @RequestParam(value = "bookingCode", required = false) String bookingCode,
        @RequestParam(value = "phone", required = false) String phone,
        @RequestParam(value = "page", defaultValue = "0") int page,
        @RequestParam(value = "size", defaultValue = "8") int size,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        Model model
    ) {
        bookingHistorySupport.populateModel(statusFilter, bookingCode, phone, page, size, userDetails, model, "/customer/bookings");
        return "customer/bookings";
    }

    @GetMapping("/bookings/{id}/invoice")
    public ResponseEntity<byte[]> downloadCustomerBookingInvoicePdf(
        @PathVariable("id") Long bookingId,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        HttpServletRequest request
    ) {
        OnlineBookingResponseDTO booking = onlineBookingService.getCustomerBookingDetail(bookingId, userDetails.getAccountId());
        return InvoicePdfHttpSupport.buildInvoicePdfResponse(
            booking, invoiceRepository, paymentRepository, qrInvoiceService, request
        );
    }

    @GetMapping("/bookings/{id}")
    public String showCustomerBookingDetail(
        @PathVariable("id") Long bookingId,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        Model model
    ) {
        OnlineBookingResponseDTO booking = onlineBookingService.getCustomerBookingDetail(bookingId, userDetails.getAccountId());
        ReviewDTO existingReview = reviewService.getReviewByBookingForCustomer(bookingId, userDetails.getAccountId());

        model.addAttribute("pageTitle",
            (I18nTextService.isCurrentLocaleEn() ? "Booking Details " : "Chi tiết đơn ") + booking.getBookingCode());
        model.addAttribute("booking", booking);
        model.addAttribute("existingReview", existingReview);
        model.addAttribute("loyalty", membershipService.getCustomerLoyaltySummary(userDetails.getAccountId()));
        model.addAttribute("isLoggedIn", true);
        return "customer/booking-detail";
    }

    @GetMapping("/wishlist")
    public String showWishlist(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        Model model
    ) {
        List<WishlistItemDTO> items = wishlistService.getWishlistItems(userDetails.getAccountId());
        LocalDate defaultCheckIn = LocalDate.now().plusDays(1);
        LocalDate defaultCheckOut = defaultCheckIn.plusDays(1);

        model.addAttribute("pageTitle",
            I18nTextService.isCurrentLocaleEn() ? "Saved Wishlist" : "Danh sách phòng yêu thích");
        model.addAttribute("wishlistItems", items);
        model.addAttribute("defaultCheckIn", defaultCheckIn);
        model.addAttribute("defaultCheckOut", defaultCheckOut);
        return "customer/wishlist";
    }

    @GetMapping("/bookings/{id}/review")
    public String showWriteReviewPage(
        @PathVariable("id") Long bookingId,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        Model model
    ) {
        prepareWriteReviewModel(bookingId, userDetails.getAccountId(), model, 5, "");
        return "customer/write-review";
    }

    @PostMapping("/bookings/{id}/review")
    public String submitReviewForm(
        @PathVariable("id") Long bookingId,
        @RequestParam(value = "ratingStars", required = false) Integer ratingStars,
        @RequestParam(value = "commentText", required = false) String commentText,
        @RequestParam(value = "images", required = false) List<MultipartFile> images,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        try {
            ReviewDTO saved = reviewService.submitReviewFromForm(
                bookingId, ratingStars, commentText, images, userDetails.getAccountId()
            );
            String feedback = "APPROVED".equalsIgnoreCase(saved.getStatus())
                ? "Cảm ơn quý khách đã gửi đánh giá! Nhận xét của quý khách đã được hiển thị trên trang hạng phòng."
                : "Cảm ơn quý khách đã gửi đánh giá! Nhận xét đã được lưu ở trạng thái Chờ duyệt để kiểm duyệt trước khi hiển thị công khai.";
            redirectAttributes.addFlashAttribute("reviewSuccessMessage", feedback);
            redirectAttributes.addFlashAttribute("reviewBookingCode", saved.getBookingCode());
            return "redirect:/customer/bookings?reviewSubmitted=true";
        } catch (IllegalArgumentException | IllegalStateException ex) {
            model.addAttribute("reviewError", ex.getMessage());
            prepareWriteReviewModel(
                bookingId,
                userDetails.getAccountId(),
                model,
                ratingStars != null ? ratingStars : 5,
                commentText != null ? commentText : ""
            );
            return "customer/write-review";
        }
    }

    private void prepareWriteReviewModel(
        Long bookingId,
        Long accountId,
        Model model,
        Integer ratingValue,
        String commentValue
    ) {
        OnlineBookingResponseDTO booking = onlineBookingService.getCustomerBookingDetail(bookingId, accountId);
        ReviewDTO existingReview = reviewService.getReviewByBookingForCustomer(bookingId, accountId);

        model.addAttribute("pageTitle",
            (I18nTextService.isCurrentLocaleEn() ? "Write Review - " : "Viết đánh giá - ") + booking.getBookingCode());
        model.addAttribute("booking", booking);
        model.addAttribute("existingReview", existingReview);
        model.addAttribute("ratingValue", ratingValue);
        model.addAttribute("commentValue", commentValue);
        model.addAttribute("cloudinaryConfigured", cloudinaryStorageService.isConfigured());
    }
}
