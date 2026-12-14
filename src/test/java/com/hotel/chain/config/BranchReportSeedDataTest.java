package com.hotel.chain.config;

import com.hotel.chain.dto.response.BranchReportResponseDTO;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.Invoice;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.InvoiceStatus;
import com.hotel.chain.repository.BookingRepository;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.repository.InvoiceRepository;
import com.hotel.chain.service.BranchReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Kiểm tra bộ dữ liệu seed phục vụ báo cáo doanh thu (UC-22).
 * Các phép so sánh dùng ngưỡng tối thiểu vì test khác có thể thêm dữ liệu vào cùng H2.
 */
@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
class BranchReportSeedDataTest {

    @Autowired
    private BranchReportService branchReportService;

    @Autowired
    private HotelBranchRepository branchRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Test
    void seedsPaidUnpaidDepositCancelledAndBoundaryInvoices() {
        assertThat(bookingRepository.findByBookingCode("RPT-HN-ROOM-SERVICE")).isPresent();
        assertThat(bookingRepository.findByBookingCode("RPT-HN-ROOM-ONLY")).isPresent();
        assertThat(bookingRepository.findByBookingCode("RPT-DN-ROOM-SERVICE")).isPresent();
        assertThat(bookingRepository.findByBookingCode("RPT-HN-UNPAID")).isPresent();
        assertThat(bookingRepository.findByBookingCode("RPT-HN-DEPOSIT")).isPresent();
        assertThat(bookingRepository.findByBookingCode("RPT-HN-PREV-PAID")).isPresent();
        assertThat(bookingRepository.findByBookingCode("RPT-HN-CANCELLED")).isPresent();
        assertThat(bookingRepository.findByBookingCode("RPT-HN-CROSS-MONTH")).isPresent();
        assertThat(bookingRepository.findByBookingCode("RPT-HN-MONTH-EDGE")).isPresent();
        assertThat(bookingRepository.findByBookingCode("RPT-HN-TWO-ROOMS")).isPresent();
        assertThat(bookingRepository.findByBookingCode("RPT-HN-DETAIL-CANCELLED")).isPresent();
        assertThat(bookingRepository.findByBookingCode("RPT-HN-MONTH-START")).isPresent();
        assertThat(bookingRepository.findByBookingCode("RPT-HN-NEXT-MONTH")).isPresent();
        assertThat(bookingRepository.findByBookingCode("RPT-HN-SERVICE-ONLY")).isPresent();
        assertThat(bookingRepository.findByBookingCode("RPT-SG-PREV-PAID")).isPresent();

        Booking cancelled = bookingRepository.findByBookingCode("RPT-HN-CANCELLED").orElseThrow();
        assertThat(cancelled.getStatus()).isEqualTo(BookingStatus.CANCELLED);

        Invoice paidWithClosedAt = invoice("INV-RPT-HN-ROOM-SERVICE");
        assertThat(paidWithClosedAt.getStatus()).isEqualTo(InvoiceStatus.PAID);
        assertThat(paidWithClosedAt.getClosedAt()).isNotNull();
        assertThat(paidWithClosedAt.getRoomCharge()).isEqualByComparingTo("2800000");
        assertThat(paidWithClosedAt.getServiceCharge()).isEqualByComparingTo("450000");

        Invoice paidWithIssuedAtFallback = invoice("INV-RPT-HN-ROOM-ONLY");
        assertThat(paidWithIssuedAtFallback.getStatus()).isEqualTo(InvoiceStatus.PAID);
        assertThat(paidWithIssuedAtFallback.getClosedAt()).isNull();
        assertThat(paidWithIssuedAtFallback.getIssuedAt()).isNotNull();

        assertThat(invoice("INV-RPT-HN-UNPAID").getStatus()).isEqualTo(InvoiceStatus.UNPAID);
        assertThat(invoice("INV-RPT-HN-DEPOSIT").getStatus()).isEqualTo(InvoiceStatus.PARTIALLY_PAID);
        assertThat(invoice("INV-RPT-HN-CANCELLED").getStatus()).isEqualTo(InvoiceStatus.CANCELLED);
    }

    @Test
    void currentMonthReportCountsOnlyPaidInvoicesAndSeededOccupancy() {
        YearMonth current = YearMonth.now();
        HotelBranch hanoi = branchRepository.findByBranchCode("CN-HANOI").orElseThrow();

        BranchReportResponseDTO report = branchReportService.generateBranchReport(
            hanoi.getId(), current.getMonthValue(), current.getYear());

        assertThat(report.getDailyRevenue()).hasSize(current.lengthOfMonth());

        // 2.8tr (phòng + dịch vụ) + 5.6tr (chỉ phòng) + 2.8tr (biên đầu tháng).
        assertThat(report.getTotalRoomRevenue()).isGreaterThanOrEqualTo(new BigDecimal("11200000"));
        // 450k minibar + 250k hóa đơn chỉ có dịch vụ.
        assertThat(report.getTotalServiceRevenue()).isGreaterThanOrEqualTo(new BigDecimal("700000"));
        assertThat(report.getPaidInvoiceCount()).isGreaterThanOrEqualTo(4);

        assertThat(day(report, 1).getRoomRevenue()).isGreaterThanOrEqualTo(new BigDecimal("2800000"));
        assertThat(day(report, 4).getRoomRevenue()).isGreaterThanOrEqualTo(new BigDecimal("2800000"));
        assertThat(day(report, 4).getServiceRevenue()).isGreaterThanOrEqualTo(new BigDecimal("450000"));
        assertThat(day(report, 10).getRoomRevenue()).isGreaterThanOrEqualTo(new BigDecimal("5600000"));
        assertThat(day(report, 14).getServiceRevenue()).isGreaterThanOrEqualTo(new BigDecimal("250000"));

        // Các đơn đang lưu trú / giao tháng / nhiều phòng / phòng bị hủy.
        assertThat(report.getRoomNightsOccupied()).isGreaterThanOrEqualTo(19);
        assertThat(report.getRoomNightsAvailable()).isGreaterThanOrEqualTo(report.getRoomNightsOccupied());
    }

    @Test
    void previousAndNextMonthReportsReceiveTheirOwnInvoices() {
        YearMonth current = YearMonth.now();
        YearMonth previous = current.minusMonths(1);
        YearMonth next = current.plusMonths(1);
        HotelBranch hanoi = branchRepository.findByBranchCode("CN-HANOI").orElseThrow();

        BranchReportResponseDTO previousReport = branchReportService.generateBranchReport(
            hanoi.getId(), previous.getMonthValue(), previous.getYear());
        assertThat(previousReport.getTotalRoomRevenue()).isGreaterThanOrEqualTo(new BigDecimal("2800000"));
        assertThat(previousReport.getTotalServiceRevenue()).isGreaterThanOrEqualTo(new BigDecimal("300000"));

        BranchReportResponseDTO nextReport = branchReportService.generateBranchReport(
            hanoi.getId(), next.getMonthValue(), next.getYear());
        assertThat(nextReport.getTotalRoomRevenue()).isGreaterThanOrEqualTo(new BigDecimal("2800000"));
    }

    @Test
    void branchRevenueIsReportedSeparately() {
        YearMonth current = YearMonth.now();
        YearMonth previous = current.minusMonths(1);

        HotelBranch danang = branchRepository.findByBranchCode("CN-DANANG").orElseThrow();
        BranchReportResponseDTO danangReport = branchReportService.generateBranchReport(
            danang.getId(), current.getMonthValue(), current.getYear());
        assertThat(danangReport.getTotalRoomRevenue()).isGreaterThanOrEqualTo(new BigDecimal("16500000"));
        assertThat(danangReport.getTotalServiceRevenue()).isGreaterThanOrEqualTo(new BigDecimal("1200000"));

        HotelBranch saigon = branchRepository.findByBranchCode("CN-SAIGON").orElseThrow();
        BranchReportResponseDTO saigonPreviousReport = branchReportService.generateBranchReport(
            saigon.getId(), previous.getMonthValue(), previous.getYear());
        assertThat(saigonPreviousReport.getTotalRoomRevenue()).isGreaterThanOrEqualTo(new BigDecimal("3300000"));
        assertThat(saigonPreviousReport.getTotalServiceRevenue()).isGreaterThanOrEqualTo(new BigDecimal("500000"));
    }

    private Invoice invoice(String invoiceNumber) {
        return invoiceRepository.findByInvoiceNumber(invoiceNumber).orElseThrow();
    }

    private BranchReportResponseDTO.DailyRevenuePoint day(BranchReportResponseDTO report, int dayOfMonth) {
        return report.getDailyRevenue().get(dayOfMonth - 1);
    }
}
