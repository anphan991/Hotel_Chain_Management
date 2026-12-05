package com.hotel.chain.service;

import com.hotel.chain.dto.response.BranchReportResponseDTO;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.repository.HotelBranchRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
class BranchReportServiceTest {

    @Autowired
    private BranchReportService branchReportService;

    @Autowired
    private HotelBranchRepository branchRepository;

    @Test
    void generatesMonthlyReportForEveryBranch() {
        LocalDate today = LocalDate.now();
        assertThat(branchRepository.findAll()).isNotEmpty();

        for (HotelBranch branch : branchRepository.findAll()) {
            BranchReportResponseDTO report = branchReportService.generateBranchReport(
                branch.getId(), today.getMonthValue(), today.getYear());

            assertThat(report.getBranchId()).isEqualTo(branch.getId());
            assertThat(report.getDailyRevenue()).hasSize(today.lengthOfMonth());
            assertThat(report.getRevenueBreakdown()).hasSize(2);
            assertThat(report.getOccupancyRate()).isGreaterThanOrEqualTo(0.0);
            assertThat(report.getRoomNightsAvailable()).isGreaterThanOrEqualTo(report.getRoomNightsOccupied());
            assertThat(report.getTotalRevenue())
                .isEqualByComparingTo(report.getTotalRoomRevenue().add(report.getTotalServiceRevenue()));
        }
    }
}
