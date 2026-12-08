package com.hotel.chain.mapper;

import com.hotel.chain.dto.response.*;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.Invoice;
import com.hotel.chain.entity.Payment;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.service.I18nTextService;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

/**
 * Manual mapper chuyển đổi Entity/Domain sang DTO cho luồng thanh toán PayOS, hủy đơn và tra cứu hóa đơn.
 * Thuần Java + {@code @Builder}, chỉ inject {@link I18nTextService}, tuyệt đối không inject Repository.
 */
@Component
public class PaymentMapper {

    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private final I18nTextService i18nTextService;

    public PaymentMapper(I18nTextService i18nTextService) {
        this.i18nTextService = i18nTextService;
    }

    /**
     * Thông tin cổng thanh toán PayOS (sandbox hoặc live) để dựng {@link PayosPaymentResponseDTO}.
     */
    public record GatewayDetails(
        Long orderCode,
        String paymentLinkId,
        String checkoutUrl,
        String qrCode,
        boolean sandboxMode,
        String bankBin,
        String accountNumber,
        String accountName,
        String transferDescription
    ) {
    }

    public PayosPaymentResponseDTO toPendingPayosResponse(
        List<Booking> pendingTargets,
        List<BookedRoomItemDTO> items,
        GatewayDetails gateway,
        LocalDateTime lockExpiresAt,
        long holdMinutes,
        LocalDateTime now
    ) {
        Booking primary = pendingTargets.get(0);
        BigDecimal combinedDeposit = sumAmounts(pendingTargets, Booking::getDepositAmount);
        BigDecimal combinedTotal = sumAmounts(pendingTargets, Booking::getTotalAmount);
        List<String> allCodes = pendingTargets.stream().map(Booking::getBookingCode).toList();
        Customer customer = primary.getCustomer();
        LocalDateTime referenceTime = now != null ? now : LocalDateTime.now();

        return PayosPaymentResponseDTO.builder()
            .orderCode(gateway.orderCode())
            .paymentLinkId(gateway.paymentLinkId())
            .checkoutUrl(gateway.checkoutUrl())
            .qrCode(gateway.qrCode())
            .amount(combinedDeposit.setScale(0, RoundingMode.HALF_UP))
            .totalBookingAmount(combinedTotal.setScale(0, RoundingMode.HALF_UP))
            .status("PENDING")
            .sandboxMode(gateway.sandboxMode())
            .bankBin(gateway.bankBin())
            .accountNumber(gateway.accountNumber())
            .accountName(gateway.accountName())
            .transferDescription(gateway.transferDescription())
            .lockExpiresAt(lockExpiresAt)
            .expiresInSeconds(calcSecondsRemaining(lockExpiresAt, referenceTime))
            .primaryBookingCode(primary.getBookingCode())
            .bookingCodes(allCodes)
            .customerName(customer != null ? customer.getFullName() : "Quý khách")
            .customerEmail(customer != null ? customer.getEmail() : "")
            .customerPhone(customer != null ? customer.getPhone() : "")
            .items(items != null ? items : Collections.emptyList())
            .statusMessage("Phòng của quý khách đang được ưu tiên giữ riêng trong "
                + holdMinutes + " phút để thuận tiện hoàn tất giao dịch.")
            .build();
    }

    public PayosPaymentResponseDTO toAlreadyPaidPayosResponse(
        List<Booking> targets,
        List<BookedRoomItemDTO> items,
        boolean sandboxMode
    ) {
        Booking primary = targets.get(0);
        BigDecimal combinedDeposit = sumAmounts(targets, Booking::getDepositAmount);
        BigDecimal combinedTotal = sumAmounts(targets, Booking::getTotalAmount);
        Customer customer = primary.getCustomer();

        return PayosPaymentResponseDTO.builder()
            .orderCode(primary.getPayosOrderCode())
            .amount(combinedDeposit.setScale(0, RoundingMode.HALF_UP))
            .totalBookingAmount(combinedTotal.setScale(0, RoundingMode.HALF_UP))
            .status("PAID")
            .sandboxMode(sandboxMode)
            .primaryBookingCode(primary.getBookingCode())
            .bookingCodes(targets.stream().map(Booking::getBookingCode).toList())
            .customerName(customer != null ? customer.getFullName() : "Quý khách")
            .customerEmail(customer != null ? customer.getEmail() : "")
            .customerPhone(customer != null ? customer.getPhone() : "")
            .items(items != null ? items : Collections.emptyList())
            .statusMessage("Đơn đặt phòng của quý khách đã được xác nhận hoàn tất.")
            .build();
    }

    public PayosPaymentResponseDTO toExpiredPayosResponse(List<Booking> targets, boolean sandboxMode) {
        Booking primary = targets.get(0);
        Customer customer = primary.getCustomer();

        return PayosPaymentResponseDTO.builder()
            .status("EXPIRED")
            .sandboxMode(sandboxMode)
            .primaryBookingCode(primary.getBookingCode())
            .bookingCodes(targets.stream().map(Booking::getBookingCode).toList())
            .customerName(customer != null ? customer.getFullName() : "Quý khách")
            .customerEmail(customer != null ? customer.getEmail() : "")
            .customerPhone(customer != null ? customer.getPhone() : "")
            .expiresInSeconds(0)
            .statusMessage("Thời gian ưu tiên giữ phòng 15 phút vừa khép lại. "
                + "Mọi điểm thưởng đã áp dụng (nếu có) đã được hoàn lại tự động, quý khách có thể chọn lại phòng bất cứ lúc nào.")
            .build();
    }

    public BookingStatusResponseDTO toBookingStatusResponse(
        List<Booking> targets,
        Booking primary,
        LocalDateTime now
    ) {
        LocalDateTime referenceTime = now != null ? now : LocalDateTime.now();
        boolean allConfirmed = targets.stream().allMatch(b -> b.getStatus() == BookingStatus.CONFIRMED);
        boolean anyCancelled = targets.stream().anyMatch(b -> b.getStatus() == BookingStatus.CANCELLED);
        List<String> allCodes = targets.stream().map(Booking::getBookingCode).toList();
        BigDecimal combinedDeposit = sumAmounts(targets, Booking::getDepositAmount);
        BigDecimal combinedTotal = sumAmounts(targets, Booking::getTotalAmount);

        if (allConfirmed) {
            String joined = String.join(",", allCodes);
            String redirect = "/booking/success?bookingCode=" + primary.getBookingCode()
                + (allCodes.size() > 1 ? "&bookingCodes=" + joined : "");
            return BookingStatusResponseDTO.builder()
                .bookingCode(primary.getBookingCode())
                .bookingCodes(allCodes)
                .orderCode(primary.getPayosOrderCode())
                .status("CONFIRMED")
                .paid(true)
                .paymentLocked(false)
                .expiresInSeconds(0)
                .depositAmount(combinedDeposit)
                .totalAmount(combinedTotal)
                .redirectUrl(redirect)
                .message("Xác nhận dịch vụ hoàn tất. Đơn đặt phòng đã được ghi nhận.")
                .build();
        }
        if (anyCancelled) {
            return BookingStatusResponseDTO.builder()
                .bookingCode(primary.getBookingCode())
                .bookingCodes(allCodes)
                .orderCode(primary.getPayosOrderCode())
                .status("EXPIRED")
                .paid(false)
                .paymentLocked(false)
                .expiresInSeconds(0)
                .depositAmount(combinedDeposit)
                .totalAmount(combinedTotal)
                .message("Thời gian ưu tiên giữ phòng 15 phút vừa khép lại.")
                .build();
        }
        return BookingStatusResponseDTO.builder()
            .bookingCode(primary.getBookingCode())
            .bookingCodes(allCodes)
            .orderCode(primary.getPayosOrderCode())
            .status("PENDING")
            .paid(false)
            .paymentLocked(Boolean.TRUE.equals(primary.getPaymentLocked()))
            .lockExpiresAt(primary.getHoldExpiresAt())
            .expiresInSeconds(calcSecondsRemaining(primary.getHoldExpiresAt(), referenceTime))
            .depositAmount(combinedDeposit)
            .totalAmount(combinedTotal)
            .message("Đang chờ xác nhận giao dịch.")
            .build();
    }

    public CancelBookingResponseDTO toCancelBookingResponse(
        Booking booking,
        boolean wasConfirmed,
        boolean refundEligible,
        BigDecimal refundAmount,
        int pointsRefunded,
        boolean en
    ) {
        String responseMsg;
        if (wasConfirmed) {
            responseMsg = refundEligible
                ? (en
                    ? "Your cancellation request has been confirmed. Your advance deposit will be refunded to your account within 3 to 5 business days. We look forward to welcoming you on another journey."
                    : "Yêu cầu hủy đơn của quý khách đã được xác nhận. Khoản phí trả trước sẽ được hoàn lại về tài khoản trong 3 đến 5 ngày làm việc. Rất mong sớm được đón tiếp quý khách trong các lịch trình khác.")
                : (en
                    ? "Your cancellation request has been recorded. Because it was submitted within 48 hours of check-in, the advance payment is non-refundable under our stay policy. Thank you for choosing UTEHotel."
                    : "Yêu cầu hủy đơn của quý khách đã được ghi nhận. Do yêu cầu được gửi trong vòng 48 giờ trước giờ nhận phòng, khoản phí đã xác nhận trước chưa áp dụng hoàn lại theo chính sách. Cảm ơn quý khách đã sử dụng dịch vụ.");
        } else {
            responseMsg = en
                ? "Your room selection has been cancelled. Any redeemed loyalty points have been restored."
                : "Đã hủy lựa chọn đặt phòng của quý khách. Điểm thưởng đã áp dụng (nếu có) đã được hoàn lại.";
        }

        return CancelBookingResponseDTO.builder()
            .bookingCode(booking.getBookingCode())
            .status(BookingStatus.CANCELLED)
            .statusLabel(en ? "Cancelled" : "Đã hủy")
            .refundEligible(refundEligible)
            .refundAmount(refundAmount)
            .pointsRefunded(pointsRefunded)
            .message(responseMsg)
            .build();
    }

    public InvoiceView toInvoiceView(OnlineBookingResponseDTO booking, Invoice invoice, boolean en) {
        if (invoice != null) {
            return new InvoiceView(
                invoice.getInvoiceNumber(),
                i18nTextService.invoiceStatus(invoice.getStatus(), en),
                invoice.getIssuedAt() != null ? DATE_TIME_FMT.format(invoice.getIssuedAt()) : "-",
                safeAmount(invoice.getRoomCharge()),
                safeAmount(invoice.getServiceCharge()),
                safeAmount(invoice.getDiscountAmount()),
                safeAmount(invoice.getServiceCreditApplied()),
                safeAmount(invoice.getTotalAmount()),
                safeAmount(invoice.getDepositDeducted()),
                safeAmount(invoice.getRemainingAmount()),
                true
            );
        }

        BigDecimal total = safeAmount(booking.getTotalAmount());
        BigDecimal prepaid = safeAmount(booking.getDepositAmount());
        BigDecimal remaining = total.subtract(prepaid).max(BigDecimal.ZERO);
        String issued = booking.getCreatedAt() != null ? DATE_TIME_FMT.format(booking.getCreatedAt()) : "-";
        return new InvoiceView(
            "BK-" + booking.getBookingCode(),
            i18nTextService.provisionalInvoiceStatus(en),
            issued,
            total,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            total,
            prepaid,
            remaining,
            false
        );
    }

    public PaymentRowView toPaymentRowView(Payment payment, boolean en) {
        return new PaymentRowView(
            payment.getPaymentTime() != null ? DATE_TIME_FMT.format(payment.getPaymentTime()) : "-",
            i18nTextService.transactionType(payment.getTransactionType(), en),
            i18nTextService.paymentMethod(payment.getPaymentMethod(), en),
            formatDisplayTxCode(payment.getTransactionCode()),
            i18nTextService.paymentStatus(payment.getPaymentStatus(), en),
            safeAmount(payment.getAmount())
        );
    }

    public List<PaymentRowView> toPaymentRowViews(List<Payment> payments, boolean en) {
        if (payments == null || payments.isEmpty()) {
            return Collections.emptyList();
        }
        return payments.stream()
            .map(p -> toPaymentRowView(p, en))
            .toList();
    }

    private String formatDisplayTxCode(String rawCode) {
        if (!StringUtils.hasText(rawCode)) {
            return "-";
        }
        String trimmed = rawCode.trim();
        if (trimmed.startsWith("PAYOS-")) {
            return "VQR-" + trimmed.substring(6);
        }
        return trimmed;
    }

    private long calcSecondsRemaining(LocalDateTime expiresAt, LocalDateTime now) {
        if (expiresAt == null) {
            return 0L;
        }
        return Math.max(0L, Duration.between(now, expiresAt).getSeconds());
    }

    private BigDecimal sumAmounts(List<Booking> bookings, java.util.function.Function<Booking, BigDecimal> extractor) {
        if (bookings == null || bookings.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return bookings.stream()
            .map(b -> safeAmount(extractor.apply(b)))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal safeAmount(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}
