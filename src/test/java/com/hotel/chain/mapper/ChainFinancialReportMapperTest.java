package com.hotel.chain.mapper;

import com.hotel.chain.dto.response.BranchFinancialComparisonRowDTO;
import com.hotel.chain.dto.response.ChainFinancialReportDTO;
import com.hotel.chain.entity.HotelBranch;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ChainFinancialReportMapperTest {

    private final ChainFinancialReportMapper mapper = new ChainFinancialReportMapper();

    @Test
    void mapsComparisonRowsAndAggregatesTotalsAccurately() {
        HotelBranch hn = HotelBranch.builder()
            .branchCode("CN-HANOI")
            .branchName("UTEHotel Hà Nội")
            .city("Hà Nội")
            .starRating(5)
            .build();
        hn.setId(1L);
        HotelBranch dn = HotelBranch.builder()
            .branchCode("CN-DANANG")
            .branchName("UTEHotel Đà Nẵng")
            .city("Đà Nẵng")
            .starRating(5)
            .build();
        dn.setId(2L);

        BigDecimal chainNet = new BigDecimal("10000000");

        BranchFinancialComparisonRowDTO row1 = mapper.toComparisonRow(
            hn, "UTEHotel Hà Nội", "Hà Nội", 20,
            new BigDecimal("6000000"), new BigDecimal("1500000"),
            new BigDecimal("500000"), new BigDecimal("7000000"),
            12L, 65.4321, chainNet
        );
        BranchFinancialComparisonRowDTO row2 = mapper.toComparisonRow(
            dn, "UTEHotel Đà Nẵng", "Đà Nẵng", 15,
            new BigDecimal("3200000"), new BigDecimal("300000"),
            new BigDecimal("500000"), new BigDecimal("3000000"),
            5L, 42.18, chainNet
        );

        assertThat(row1.getContributionPercent()).isEqualTo(70.0);
        assertThat(row1.getOccupancyRate()).isEqualTo(65.4);
        assertThat(row2.getContributionPercent()).isEqualTo(30.0);
        assertThat(row2.getOccupancyRate()).isEqualTo(42.2);

        ChainFinancialReportDTO report = mapper.toReportDto(
            "MONTH",
            "Tháng 12/2026",
            LocalDate.of(2026, 12, 1),
            LocalDate.of(2026, 12, 31),
            12,
            2026,
            null,
            List.of(row1, row2),
            53.86
        );

        assertThat(report.getTotalRoomRevenue()).isEqualByComparingTo("9200000");
        assertThat(report.getTotalServiceRevenue()).isEqualByComparingTo("1800000");
        assertThat(report.getTotalDiscount()).isEqualByComparingTo("1000000");
        assertThat(report.getTotalNetRevenue()).isEqualByComparingTo("10000000");
        assertThat(report.getTotalCompletedBookings()).isEqualTo(17L);
        assertThat(report.getAverageOccupancyRate()).isEqualTo(53.9);
        assertThat(report.getRows()).hasSize(2);
    }

    @Test
    void handlesZeroChainNetRevenueAndNullRowsGracefully() {
        HotelBranch branch = HotelBranch.builder()
            .branchCode("CN-HCM")
            .branchName("UTEHotel Sài Gòn")
            .city("TP.HCM")
            .starRating(5)
            .build();
        branch.setId(3L);

        BranchFinancialComparisonRowDTO zeroRow = mapper.toComparisonRow(
            branch, "UTEHotel Sài Gòn", "TP.HCM", 10,
            null, null, null, null,
            0L, 0.0, BigDecimal.ZERO
        );
        assertThat(zeroRow.getContributionPercent()).isZero();
        assertThat(zeroRow.getNetRevenue()).isEqualByComparingTo("0");

        ChainFinancialReportDTO emptyReport = mapper.toReportDto(
            "YEAR", "Năm 2026",
            LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
            null, 2026, null, null, 0.0
        );
        assertThat(emptyReport.getRows()).isEmpty();
        assertThat(emptyReport.getTotalNetRevenue()).isEqualByComparingTo("0");
    }
}
