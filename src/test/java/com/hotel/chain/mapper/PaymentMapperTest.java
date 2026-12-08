package com.hotel.chain.mapper;

import com.hotel.chain.dto.response.*;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.Invoice;
import com.hotel.chain.entity.Payment;
import com.hotel.chain.entity.enums.*;
import com.hotel.chain.service.I18nTextService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentMapperTest {

    private final PaymentMapper mapper = new PaymentMapper(new I18nTextService());

    @Test
    void mapsPayosPendingPaidAndExpiredResponses() {
        Customer customer = Customer.builder()
            .fullName("Le Thi B")
            .email("b@example.com")
            .phone("0912345678")
            .build();
        Booking b1 = booking("BK-1", BookingStatus.PENDING, new BigDecimal("2000000"), new BigDecimal("1000000"), 123456L, customer);
        Booking b2 = booking("BK-2", BookingStatus.PENDING, new BigDecimal("3000000"), new BigDecimal("1500000"), 123456L, customer);

        LocalDateTime now = LocalDateTime.of(2026, 12, 10, 12, 0, 0);
        LocalDateTime expiresAt = now.plusMinutes(10);
        BookedRoomItemDTO item = BookedRoomItemDTO.builder().bookingCode("BK-1").roomNumber("101").build();
        PaymentMapper.GatewayDetails gateway = new PaymentMapper.GatewayDetails(
            123456L, "LINK-1", "https://pay.example.com", "QR-DATA",
            true, "970407", "190368689999", "UTEHOTEL COLLECTION", "TT BK1"
        );

        PayosPaymentResponseDTO pending = mapper.toPendingPayosResponse(
            List.of(b1, b2),
            List.of(item),
            gateway,
            expiresAt,
            15L,
            now
        );
        assertThat(pending.getStatus()).isEqualTo("PENDING");
        assertThat(pending.getAmount()).isEqualByComparingTo("2500000");
        assertThat(pending.getTotalBookingAmount()).isEqualByComparingTo("5000000");
        assertThat(pending.getExpiresInSeconds()).isEqualTo(600L);
        assertThat(pending.getBookingCodes()).containsExactly("BK-1", "BK-2");
        assertThat(pending.getItems()).hasSize(1);

        PayosPaymentResponseDTO paid = mapper.toAlreadyPaidPayosResponse(List.of(b1, b2), List.of(item), true);
        assertThat(paid.getStatus()).isEqualTo("PAID");
        assertThat(paid.getOrderCode()).isEqualTo(123456L);

        b1.setCustomer(null);
        PayosPaymentResponseDTO expired = mapper.toExpiredPayosResponse(List.of(b1), true);
        assertThat(expired.getStatus()).isEqualTo("EXPIRED");
        assertThat(expired.getCustomerName()).isEqualTo("Quý khách");
        assertThat(expired.getExpiresInSeconds()).isZero();
    }

    @Test
    void mapsBookingStatusAndCancelResponses() {
        Customer customer = Customer.builder().fullName("Khach C").email("c@example.com").phone("0900").build();
        Booking b1 = booking("BK-10", BookingStatus.CONFIRMED, new BigDecimal("4000000"), new BigDecimal("2000000"), 888L, customer);
        Booking b2 = booking("BK-11", BookingStatus.CONFIRMED, new BigDecimal("2000000"), new BigDecimal("1000000"), 888L, customer);

        BookingStatusResponseDTO confirmed = mapper.toBookingStatusResponse(List.of(b1, b2), b1, LocalDateTime.now());
        assertThat(confirmed.getStatus()).isEqualTo("CONFIRMED");
        assertThat(confirmed.isPaid()).isTrue();
        assertThat(confirmed.getRedirectUrl()).isEqualTo("/booking/success?bookingCode=BK-10&bookingCodes=BK-10,BK-11");

        b2.setStatus(BookingStatus.CANCELLED);
        BookingStatusResponseDTO expired = mapper.toBookingStatusResponse(List.of(b1, b2), b1, LocalDateTime.now());
        assertThat(expired.getStatus()).isEqualTo("EXPIRED");
        assertThat(expired.isPaid()).isFalse();

        b1.setStatus(BookingStatus.PENDING);
        b1.setPaymentLocked(true);
        LocalDateTime now = LocalDateTime.of(2026, 12, 10, 9, 0);
        b1.setHoldExpiresAt(now.plusSeconds(120));
        BookingStatusResponseDTO pending = mapper.toBookingStatusResponse(List.of(b1), b1, now);
        assertThat(pending.getStatus()).isEqualTo("PENDING");
        assertThat(pending.isPaymentLocked()).isTrue();
        assertThat(pending.getExpiresInSeconds()).isEqualTo(120L);

        CancelBookingResponseDTO cancelledEn = mapper.toCancelBookingResponse(
            b1, true, false, BigDecimal.ZERO, 200, true
        );
        assertThat(cancelledEn.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(cancelledEn.getStatusLabel()).isEqualTo("Cancelled");
        assertThat(cancelledEn.getPointsRefunded()).isEqualTo(200);
        assertThat(cancelledEn.getMessage()).contains("within 48 hours of check-in");
    }

    @Test
    void mapsInvoiceAndPaymentRowsWithI18nAndVqrPrefix() {
        LocalDateTime ts = LocalDateTime.of(2026, 12, 10, 14, 30);
        OnlineBookingResponseDTO bookingDto = OnlineBookingResponseDTO.builder()
            .bookingCode("BK-2026-ZZ99")
            .totalAmount(new BigDecimal("3000000"))
            .depositAmount(new BigDecimal("1500000"))
            .createdAt(ts)
            .build();

        InvoiceView provisional = mapper.toInvoiceView(bookingDto, null, true);
        assertThat(provisional.isFormalInvoice()).isFalse();
        assertThat(provisional.getInvoiceNumber()).isEqualTo("BK-BK-2026-ZZ99");
        assertThat(provisional.getRemainingAmount()).isEqualByComparingTo("1500000");

        Invoice invoice = Invoice.builder()
            .invoiceNumber("INV-2026-ZZ99")
            .status(InvoiceStatus.PARTIALLY_PAID)
            .issuedAt(ts)
            .roomCharge(new BigDecimal("3000000"))
            .serviceCharge(BigDecimal.ZERO)
            .discountAmount(BigDecimal.ZERO)
            .serviceCreditApplied(BigDecimal.ZERO)
            .totalAmount(new BigDecimal("3000000"))
            .depositDeducted(new BigDecimal("1500000"))
            .remainingAmount(new BigDecimal("1500000"))
            .build();
        InvoiceView formal = mapper.toInvoiceView(bookingDto, invoice, false);
        assertThat(formal.isFormalInvoice()).isTrue();
        assertThat(formal.getInvoiceNumber()).isEqualTo("INV-2026-ZZ99");
        assertThat(formal.getIssuedAtText()).isEqualTo("10-12-2026 14:30");

        Payment payment = Payment.builder()
            .paymentTime(ts)
            .transactionType(TransactionType.DEPOSIT)
            .paymentMethod(PaymentMethod.PAYOS)
            .transactionCode("PAYOS-998877")
            .paymentStatus(PaymentStatus.SUCCESS)
            .amount(new BigDecimal("1500000"))
            .build();
        List<PaymentRowView> rows = mapper.toPaymentRowViews(List.of(payment), false);
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).getTransactionCode()).isEqualTo("VQR-998877");
        assertThat(rows.get(0).getAmount()).isEqualByComparingTo("1500000");
    }

    private Booking booking(
        String code,
        BookingStatus status,
        BigDecimal total,
        BigDecimal deposit,
        Long orderCode,
        Customer customer
    ) {
        return Booking.builder()
            .bookingCode(code)
            .status(status)
            .totalAmount(total)
            .depositAmount(deposit)
            .payosOrderCode(orderCode)
            .customer(customer)
            .build();
    }
}
