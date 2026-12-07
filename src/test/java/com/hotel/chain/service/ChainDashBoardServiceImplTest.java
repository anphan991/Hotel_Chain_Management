package com.hotel.chain.service;

import com.hotel.chain.dto.response.BranchReportResponseDTO;
import com.hotel.chain.dto.response.ChainDashBoardResponseDTO;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.repository.BookingRepository;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.repository.RoomRepository;
import com.hotel.chain.service.impl.ChainDashBoardServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.i18n.LocaleContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChainDashBoardServiceImplTest {

    @Mock
    private HotelBranchRepository branchRepository;

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private BranchReportService branchReportService;

    private final I18nTextService i18nTextService = new I18nTextService();

    private ChainDashBoardServiceImpl service;

    private HotelBranch hanoi;
    private HotelBranch danang;

    @BeforeEach
    void setUp() {
        LocaleContextHolder.setLocale(Locale.forLanguageTag("vi"));
        service = new ChainDashBoardServiceImpl(
            branchRepository, roomRepository, bookingRepository, branchReportService, i18nTextService);

        hanoi = HotelBranch.builder()
            .branchCode("CN-HANOI")
            .branchName("UTEHotel Heritage Hà Nội")
            .city("Hà Nội")
            .starRating(5)
            .build();
        hanoi.setId(1L);

        danang = HotelBranch.builder()
            .branchCode("CN-DANANG")
            .branchName("UTEHotel Sanctuary Đà Nẵng")
            .city("Đà Nẵng")
            .starRating(5)
            .build();
        danang.setId(2L);
    }

    @AfterEach
    void tearDown() {
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void rejectsMonthOutsideOneToTwelve() {
        assertThatThrownBy(() -> service.getChainOverview(0, 2026))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.getChainOverview(13, 2026))
            .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(branchRepository, roomRepository, bookingRepository, branchReportService);
    }

    @Test
    void rejectsYearOutsideSupportedRange() {
        assertThatThrownBy(() -> service.getChainOverview(1, 1999))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.getChainOverview(1, 2101))
            .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(branchRepository, roomRepository, bookingRepository, branchReportService);
    }

    @Test
    void aggregatesChainKpisAndRanksBranchesByRevenue() {
        when(branchRepository.findAll()).thenReturn(List.of(hanoi, danang));
        when(branchRepository.findByIsActiveTrueOrderByStarRatingDescIdAsc()).thenReturn(List.of(hanoi, danang));
        when(roomRepository.count()).thenReturn(13L);
        when(bookingRepository.countByCreatedAtBetween(any(LocalDateTime.class), any(LocalDateTime.class)))
            .thenReturn(4L);
        when(bookingRepository.countByStatus(BookingStatus.CHECKED_IN)).thenReturn(2L);
        when(bookingRepository.findRecentChainBookings(any())).thenReturn(List.of());

        BranchReportResponseDTO hanoiReport = BranchReportResponseDTO.builder()
            .branchId(1L)
            .totalRoomRevenue(new BigDecimal("2800000"))
            .totalServiceRevenue(new BigDecimal("450000"))
            .totalRevenue(new BigDecimal("3250000"))
            .paidInvoiceCount(1)
            .roomNightsOccupied(20)
            .roomNightsAvailable(150)
            .occupancyRate(13.3)
            .build();
        BranchReportResponseDTO danangReport = BranchReportResponseDTO.builder()
            .branchId(2L)
            .totalRoomRevenue(new BigDecimal("16500000"))
            .totalServiceRevenue(new BigDecimal("1200000"))
            .totalRevenue(new BigDecimal("17700000"))
            .paidInvoiceCount(1)
            .roomNightsOccupied(3)
            .roomNightsAvailable(100)
            .occupancyRate(3.0)
            .build();
        when(branchReportService.generateBranchReport(1L, 12, 2026)).thenReturn(hanoiReport);
        when(branchReportService.generateBranchReport(2L, 12, 2026)).thenReturn(danangReport);

        ChainDashBoardResponseDTO result = service.getChainOverview(12, 2026);

        assertThat(result.getMonth()).isEqualTo(12);
        assertThat(result.getYear()).isEqualTo(2026);
        assertThat(result.getTotalRevenue()).isEqualByComparingTo("20950000");
        assertThat(result.getRoomRevenue()).isEqualByComparingTo("19300000");
        assertThat(result.getServiceRevenue()).isEqualByComparingTo("1650000");
        assertThat(result.getPaidInvoiceCount()).isEqualTo(2);
        assertThat(result.getTotalBranches()).isEqualTo(2);
        assertThat(result.getActiveBranches()).isEqualTo(2);
        assertThat(result.getTotalRooms()).isEqualTo(13);
        assertThat(result.getNewBookingsThisMonth()).isEqualTo(4);
        assertThat(result.getInHouseBookings()).isEqualTo(2);
        // Weighted: (20 + 3) / (150 + 100) = 9.2%
        assertThat(result.getAverageOccupancyRate()).isEqualTo(9.2);
        // Ranked descending by revenue.
        assertThat(result.getBranches()).extracting(ChainDashBoardResponseDTO.BranchPerformance::getBranchId)
            .containsExactly(2L, 1L);
        assertThat(result.getBranches()).extracting(ChainDashBoardResponseDTO.BranchPerformance::getRevenue)
            .containsExactly(new BigDecimal("17700000"), new BigDecimal("3250000"));
    }

    @Test
    void handlesNoActiveBranches() {
        when(branchRepository.findAll()).thenReturn(List.of());
        when(branchRepository.findByIsActiveTrueOrderByStarRatingDescIdAsc()).thenReturn(List.of());
        when(roomRepository.count()).thenReturn(0L);
        when(bookingRepository.countByCreatedAtBetween(any(LocalDateTime.class), any(LocalDateTime.class)))
            .thenReturn(0L);
        when(bookingRepository.countByStatus(BookingStatus.CHECKED_IN)).thenReturn(0L);
        when(bookingRepository.findRecentChainBookings(any())).thenReturn(List.of());

        ChainDashBoardResponseDTO result = service.getChainOverview(1, 2026);

        assertThat(result.getTotalRevenue()).isEqualByComparingTo("0");
        assertThat(result.getBranches()).isEmpty();
        assertThat(result.getRecentBookings()).isEmpty();
        assertThat(result.getAverageOccupancyRate()).isZero();
        verifyNoInteractions(branchReportService);
    }
}
