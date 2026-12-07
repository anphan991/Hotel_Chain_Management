package com.hotel.chain.mapper;

import com.hotel.chain.dto.response.BranchReportResponseDTO;
import com.hotel.chain.dto.response.ChainDashBoardResponseDTO;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.service.I18nTextService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class ChainDashboardMapperTest {

    private ChainDashboardMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new ChainDashboardMapper(new I18nTextService());
        LocaleContextHolder.setLocale(Locale.forLanguageTag("vi"));
    }

    @AfterEach
    void tearDown() {
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void mapsBranchPerformanceFromBranchAndReport() {
        HotelBranch branch = HotelBranch.builder()
            .branchCode("CN-HANOI")
            .branchName("UTEHotel Heritage Hà Nội")
            .city("Hà Nội")
            .starRating(5)
            .build();
        branch.setId(11L);

        BranchReportResponseDTO report = BranchReportResponseDTO.builder()
            .totalRevenue(new BigDecimal("3250000.00"))
            .occupancyRate(42.5)
            .paidInvoiceCount(3)
            .build();

        ChainDashBoardResponseDTO.BranchPerformance row = mapper.toBranchPerformance(branch, report);

        assertThat(row.getBranchId()).isEqualTo(11L);
        assertThat(row.getBranchCode()).isEqualTo("CN-HANOI");
        assertThat(row.getBranchName()).isEqualTo("UTEHotel Heritage Hà Nội");
        assertThat(row.getCity()).isEqualTo("Hà Nội");
        assertThat(row.getStarRating()).isEqualTo(5);
        assertThat(row.getRevenue()).isEqualByComparingTo("3250000.00");
        assertThat(row.getOccupancyRate()).isEqualTo(42.5);
        assertThat(row.getPaidInvoiceCount()).isEqualTo(3);
    }

    @Test
    void mapsBranchPerformanceWithNullRevenueToZero() {
        HotelBranch branch = HotelBranch.builder()
            .branchCode("CN-X")
            .branchName("Chi nhánh X")
            .build();
        branch.setId(1L);

        BranchReportResponseDTO report = BranchReportResponseDTO.builder()
            .totalRevenue(null)
            .paidInvoiceCount(0)
            .build();

        ChainDashBoardResponseDTO.BranchPerformance row = mapper.toBranchPerformance(branch, report);

        assertThat(row.getRevenue()).isEqualByComparingTo("0");
    }

    @Test
    void mapsRecentBookingWithBranchAndCustomer() {
        HotelBranch branch = HotelBranch.builder()
            .branchName("UTEHotel Sanctuary Đà Nẵng")
            .build();
        Customer customer = Customer.builder().fullName("Nguyễn Minh Ngọc").build();

        Booking booking = Booking.builder()
            .bookingCode("BK-202611-001")
            .branch(branch)
            .customer(customer)
            .checkInDate(LocalDate.of(2026, 11, 13))
            .checkOutDate(LocalDate.of(2026, 11, 15))
            .totalAmount(new BigDecimal("2800000.00"))
            .status(BookingStatus.CONFIRMED)
            .build();
        booking.setId(99L);
        booking.setCreatedAt(LocalDateTime.of(2026, 11, 1, 9, 30));

        ChainDashBoardResponseDTO.RecentBooking row = mapper.toRecentBooking(booking);

        assertThat(row.getBookingId()).isEqualTo(99L);
        assertThat(row.getBookingCode()).isEqualTo("BK-202611-001");
        assertThat(row.getBranchName()).isEqualTo("UTEHotel Sanctuary Đà Nẵng");
        assertThat(row.getCustomerName()).isEqualTo("Nguyễn Minh Ngọc");
        assertThat(row.getCheckInDate()).isEqualTo(LocalDate.of(2026, 11, 13));
        assertThat(row.getCheckOutDate()).isEqualTo(LocalDate.of(2026, 11, 15));
        assertThat(row.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(row.getStatusLabel()).isEqualTo("Đã xác nhận đặt phòng");
        assertThat(row.getTotalAmount()).isEqualByComparingTo("2800000.00");
        assertThat(row.getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 11, 1, 9, 30));
    }
}
