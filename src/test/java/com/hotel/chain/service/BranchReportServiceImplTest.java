package com.hotel.chain.service;

import com.hotel.chain.dto.response.BranchReportResponseDTO;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.repository.BookingDetailRepository;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.repository.InvoiceRepository;
import com.hotel.chain.repository.RoomRepository;
import com.hotel.chain.repository.projection.BookingStayProjection;
import com.hotel.chain.repository.projection.InvoiceRevenueProjection;
import com.hotel.chain.service.impl.BranchReportServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BranchReportServiceImplTest {

    private static final long BRANCH_ID = 7L;

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private BookingDetailRepository bookingDetailRepository;

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private HotelBranchRepository branchRepository;

    @InjectMocks
    private BranchReportServiceImpl service;

    private HotelBranch branch;

    @BeforeEach
    void setUp() {
        branch = HotelBranch.builder()
            .branchCode("CN-TEST")
            .branchName("Chi nhánh Kiểm Thử")
            .build();
        branch.setId(BRANCH_ID);
    }

    @Test
    void rejectsMonthOutsideOneToTwelve() {
        assertThatThrownBy(() -> service.generateBranchReport(BRANCH_ID, 0, 2026))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Tháng");

        assertThatThrownBy(() -> service.generateBranchReport(BRANCH_ID, 13, 2026))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Tháng");

        verifyNoInteractions(invoiceRepository, bookingDetailRepository, roomRepository, branchRepository);
    }

    @Test
    void rejectsYearOutsideSupportedRange() {
        assertThatThrownBy(() -> service.generateBranchReport(BRANCH_ID, 1, 1999))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Năm");

        assertThatThrownBy(() -> service.generateBranchReport(BRANCH_ID, 1, 2101))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Năm");

        verifyNoInteractions(invoiceRepository, bookingDetailRepository, roomRepository, branchRepository);
    }

    @Test
    void throwsWhenBranchDoesNotExist() {
        when(branchRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.generateBranchReport(99L, 2, 2026))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("99");
    }

    @Test
    void returnsZeroFilledReportWhenThereIsNoRevenueOrRoom() {
        stubReportSources(List.of(), List.of(), List.of());

        BranchReportResponseDTO report = service.generateBranchReport(BRANCH_ID, 2, 2026);

        assertThat(report.getBranchId()).isEqualTo(BRANCH_ID);
        assertThat(report.getBranchName()).isEqualTo("Chi nhánh Kiểm Thử");
        assertThat(report.getMonth()).isEqualTo(2);
        assertThat(report.getYear()).isEqualTo(2026);
        assertThat(report.getTotalRoomRevenue()).isEqualByComparingTo("0");
        assertThat(report.getTotalServiceRevenue()).isEqualByComparingTo("0");
        assertThat(report.getTotalRevenue()).isEqualByComparingTo("0");
        assertThat(report.getPaidInvoiceCount()).isZero();
        assertThat(report.getRoomNightsAvailable()).isZero();
        assertThat(report.getRoomNightsOccupied()).isZero();
        assertThat(report.getOccupancyRate()).isZero();
        assertThat(report.getDailyRevenue()).hasSize(28);
        assertThat(report.getDailyRevenue().get(0).getDate()).isEqualTo(LocalDate.of(2026, 2, 1));
        assertThat(report.getDailyRevenue().get(27).getDate()).isEqualTo(LocalDate.of(2026, 2, 28));
        assertThat(report.getDailyRevenue())
            .allSatisfy(point -> assertThat(point.getTotalRevenue()).isEqualByComparingTo("0"));
        assertThat(report.getRevenueBreakdown()).hasSize(2);
        assertThat(report.getRevenueBreakdown().get(0).getLabel()).isEqualTo("Doanh thu tiền phòng");
        assertThat(report.getRevenueBreakdown().get(0).getPercentage()).isZero();
        assertThat(report.getRevenueBreakdown().get(1).getLabel()).isEqualTo("Doanh thu dịch vụ");
        assertThat(report.getRevenueBreakdown().get(1).getPercentage()).isZero();
        assertThat(report.getOccupancyByRoomType()).isEmpty();
    }

    @Test
    void aggregatesRevenueByDayAndIgnoresRowsWithoutRecognizedDate() {
        stubReportSources(List.of(
            invoiceRow(LocalDateTime.of(2026, 2, 3, 10, 0), "1000000", "200000"),
            invoiceRow(LocalDateTime.of(2026, 2, 3, 18, 30), "500000", "0"),
            invoiceRow(LocalDateTime.of(2026, 2, 10, 9, 15), "0", "300000"),
            invoiceRow(null, "9999999", "9999999")
        ), List.of(), List.of());

        BranchReportResponseDTO report = service.generateBranchReport(BRANCH_ID, 2, 2026);

        assertThat(report.getTotalRoomRevenue()).isEqualByComparingTo("1500000");
        assertThat(report.getTotalServiceRevenue()).isEqualByComparingTo("500000");
        assertThat(report.getTotalRevenue()).isEqualByComparingTo("2000000");
        assertThat(report.getPaidInvoiceCount()).isEqualTo(3);
        assertThat(report.getDailyRevenue()).hasSize(28);

        BranchReportResponseDTO.DailyRevenuePoint day3 = report.getDailyRevenue().get(2);
        assertThat(day3.getDate()).isEqualTo(LocalDate.of(2026, 2, 3));
        assertThat(day3.getRoomRevenue()).isEqualByComparingTo("1500000");
        assertThat(day3.getServiceRevenue()).isEqualByComparingTo("200000");
        assertThat(day3.getTotalRevenue()).isEqualByComparingTo("1700000");

        BranchReportResponseDTO.DailyRevenuePoint day10 = report.getDailyRevenue().get(9);
        assertThat(day10.getRoomRevenue()).isEqualByComparingTo("0");
        assertThat(day10.getServiceRevenue()).isEqualByComparingTo("300000");
        assertThat(day10.getTotalRevenue()).isEqualByComparingTo("300000");

        assertThat(report.getRevenueBreakdown().get(0).getPercentage()).isEqualTo(75.0);
        assertThat(report.getRevenueBreakdown().get(1).getPercentage()).isEqualTo(25.0);
    }

    @Test
    void treatsNullInvoiceChargesAsZero() {
        stubReportSources(List.of(
            invoiceRow(LocalDateTime.of(2026, 2, 1, 8, 0), null, null)
        ), List.of(), List.of());

        BranchReportResponseDTO report = service.generateBranchReport(BRANCH_ID, 2, 2026);

        assertThat(report.getTotalRevenue()).isEqualByComparingTo("0");
        assertThat(report.getPaidInvoiceCount()).isEqualTo(1);
        assertThat(report.getRevenueBreakdown())
            .allSatisfy(share -> assertThat(share.getPercentage()).isZero());
    }

    @Test
    void computesOccupancyByClampingStaysToTheReportedMonth() {
        RoomType deluxe = roomType(10L, "Deluxe");
        RoomType suite = roomType(20L, "Suite");
        List<Room> rooms = List.of(
            room(deluxe), room(deluxe), room(suite)
        );

        stubReportSources(List.of(), rooms, List.of(
            // Bắt đầu từ tháng trước -> chỉ 2 đêm thuộc tháng 4.
            stay(LocalDate.of(2026, 3, 30), LocalDate.of(2026, 4, 2), 10L),
            // Kết thúc ở tháng sau -> chỉ 2 đêm thuộc tháng 4.
            stay(LocalDate.of(2026, 4, 29), LocalDate.of(2026, 5, 3), 20L),
            // Nằm trọn trong tháng 4.
            stay(LocalDate.of(2026, 4, 10), LocalDate.of(2026, 4, 13), 10L)
        ));

        BranchReportResponseDTO report = service.generateBranchReport(BRANCH_ID, 4, 2026);

        assertThat(report.getRoomNightsAvailable()).isEqualTo(90);
        assertThat(report.getRoomNightsOccupied()).isEqualTo(6);
        assertThat(report.getOccupancyRate()).isEqualTo(6.7);

        assertThat(report.getOccupancyByRoomType()).hasSize(2);
        BranchReportResponseDTO.RoomTypeOccupancy deluxeRow = report.getOccupancyByRoomType().get(0);
        assertThat(deluxeRow.getRoomTypeName()).isEqualTo("Deluxe");
        assertThat(deluxeRow.getTotalRooms()).isEqualTo(2);
        assertThat(deluxeRow.getRoomNightsAvailable()).isEqualTo(60);
        assertThat(deluxeRow.getRoomNightsOccupied()).isEqualTo(4);
        assertThat(deluxeRow.getOccupancyRate()).isEqualTo(6.7);

        BranchReportResponseDTO.RoomTypeOccupancy suiteRow = report.getOccupancyByRoomType().get(1);
        assertThat(suiteRow.getRoomTypeName()).isEqualTo("Suite");
        assertThat(suiteRow.getTotalRooms()).isEqualTo(1);
        assertThat(suiteRow.getRoomNightsAvailable()).isEqualTo(30);
        assertThat(suiteRow.getRoomNightsOccupied()).isEqualTo(2);
        assertThat(suiteRow.getOccupancyRate()).isEqualTo(6.7);
    }

    @Test
    void handlesFullMonthWithoutAnyOccupancy() {
        RoomType deluxe = roomType(10L, "Deluxe");
        stubReportSources(List.of(), List.of(room(deluxe), room(deluxe)), List.of());

        BranchReportResponseDTO report = service.generateBranchReport(BRANCH_ID, 4, 2026);

        assertThat(report.getRoomNightsAvailable()).isEqualTo(60);
        assertThat(report.getRoomNightsOccupied()).isZero();
        assertThat(report.getOccupancyRate()).isZero();
        assertThat(report.getOccupancyByRoomType()).hasSize(1);
        assertThat(report.getOccupancyByRoomType().get(0).getOccupancyRate()).isZero();
    }

    private void stubReportSources(
        List<InvoiceRevenueProjection> invoices,
        List<Room> rooms,
        List<BookingStayProjection> stays
    ) {
        when(branchRepository.findById(BRANCH_ID)).thenReturn(Optional.of(branch));
        when(invoiceRepository.findPaidRevenueByBranchAndPeriod(
            eq(BRANCH_ID), any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(invoices);
        when(roomRepository.findByBranchIdWithRoomType(BRANCH_ID)).thenReturn(rooms);
        when(bookingDetailRepository.findStaysOverlappingPeriod(
            eq(BRANCH_ID), any(LocalDate.class), any(LocalDate.class), anyCollection())).thenReturn(stays);
    }

    private static InvoiceRevenueProjection invoiceRow(
        LocalDateTime recognizedAt,
        String roomCharge,
        String serviceCharge
    ) {
        InvoiceRevenueProjection row = mock(InvoiceRevenueProjection.class);
        when(row.getRecognizedAt()).thenReturn(recognizedAt);
        if (recognizedAt != null) {
            when(row.getRoomCharge()).thenReturn(roomCharge == null ? null : new BigDecimal(roomCharge));
            when(row.getServiceCharge()).thenReturn(serviceCharge == null ? null : new BigDecimal(serviceCharge));
        }
        return row;
    }

    private static BookingStayProjection stay(LocalDate checkIn, LocalDate checkOut, Long roomTypeId) {
        BookingStayProjection projection = mock(BookingStayProjection.class);
        when(projection.getCheckInDate()).thenReturn(checkIn);
        when(projection.getCheckOutDate()).thenReturn(checkOut);
        when(projection.getRoomTypeId()).thenReturn(roomTypeId);
        return projection;
    }

    private static RoomType roomType(Long id, String name) {
        RoomType type = RoomType.builder()
            .typeCode("T-" + id)
            .typeName(name)
            .basePrice(new BigDecimal("1000000"))
            .build();
        type.setId(id);
        return type;
    }

    private static Room room(RoomType roomType) {
        return Room.builder()
            .roomType(roomType)
            .roomNumber("R-" + roomType.getId())
            .build();
    }
}
