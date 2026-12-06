package com.hotel.chain.controller.web.admin;

import com.hotel.chain.dto.response.BranchReportResponseDTO;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.enums.ReviewStatus;
import com.hotel.chain.repository.AccountRepository;
import com.hotel.chain.repository.AmenityRepository;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.repository.RoomRepository;
import com.hotel.chain.repository.ServiceCategoryRepository;
import com.hotel.chain.service.BranchReportService;
import com.hotel.chain.service.I18nTextService;
import com.hotel.chain.service.ReviewModerationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Trang tổng quan quản trị toàn chuỗi cho Admin (/admin/dashboard).
 */
@Controller
@RequestMapping("/admin/dashboard")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final HotelBranchRepository branchRepository;
    private final AccountRepository accountRepository;
    private final RoomRepository roomRepository;
    private final AmenityRepository amenityRepository;
    private final ServiceCategoryRepository serviceCategoryRepository;
    private final ReviewModerationService reviewModerationService;
    private final BranchReportService branchReportService;
    private final I18nTextService i18nTextService;

    @GetMapping({"", "/"})
    public String showDashboard(Model model) {
        YearMonth currentPeriod = YearMonth.now();
        List<HotelBranch> allBranches = branchRepository.findAll();
        List<HotelBranch> activeBranches = branchRepository.findByIsActiveTrueOrderByStarRatingDescIdAsc();

        BigDecimal chainTotalRevenue = BigDecimal.ZERO;
        BigDecimal chainRoomRevenue = BigDecimal.ZERO;
        BigDecimal chainServiceRevenue = BigDecimal.ZERO;
        long chainPaidInvoices = 0L;

        List<BranchOverviewRow> branchSummaries = new ArrayList<>();
        for (HotelBranch branch : activeBranches) {
            BranchReportResponseDTO report = branchReportService.generateBranchReport(
                branch.getId(), currentPeriod.getMonthValue(), currentPeriod.getYear());

            BigDecimal totalRev = report.getTotalRevenue() != null ? report.getTotalRevenue() : BigDecimal.ZERO;
            BigDecimal roomRev = report.getTotalRoomRevenue() != null ? report.getTotalRoomRevenue() : BigDecimal.ZERO;
            BigDecimal serviceRev = report.getTotalServiceRevenue() != null ? report.getTotalServiceRevenue() : BigDecimal.ZERO;
            long invoices = report.getPaidInvoiceCount();

            chainTotalRevenue = chainTotalRevenue.add(totalRev);
            chainRoomRevenue = chainRoomRevenue.add(roomRev);
            chainServiceRevenue = chainServiceRevenue.add(serviceRev);
            chainPaidInvoices += invoices;

            branchSummaries.add(new BranchOverviewRow(
                branch.getId(),
                branch.getBranchCode(),
                i18nTextService.branchName(branch.getBranchName()),
                i18nTextService.city(branch.getCity()),
                branch.getStarRating(),
                totalRev,
                report.getOccupancyRate(),
                invoices
            ));
        }

        model.addAttribute("currentMonth", currentPeriod.getMonthValue());
        model.addAttribute("currentYear", currentPeriod.getYear());
        model.addAttribute("totalBranches", allBranches.size());
        model.addAttribute("activeBranchesCount", activeBranches.size());
        model.addAttribute("totalRooms", roomRepository.count());
        model.addAttribute("totalAccounts", accountRepository.count());
        model.addAttribute("totalAmenities", amenityRepository.count());
        model.addAttribute("totalCategories", serviceCategoryRepository.count());
        model.addAttribute("pendingReviewsCount", reviewModerationService.countByStatus(ReviewStatus.PENDING.name()));
        model.addAttribute("chainTotalRevenue", chainTotalRevenue);
        model.addAttribute("chainRoomRevenue", chainRoomRevenue);
        model.addAttribute("chainServiceRevenue", chainServiceRevenue);
        model.addAttribute("chainPaidInvoices", chainPaidInvoices);
        model.addAttribute("branchSummaries", branchSummaries);
        model.addAttribute("pageTitle", "Quản trị hệ thống (Admin)");
        return "admin/dashboard";
    }

    public record BranchOverviewRow(
        Long branchId,
        String branchCode,
        String branchName,
        String city,
        Integer starRating,
        BigDecimal totalRevenue,
        double occupancyRate,
        long paidInvoiceCount
    ) {
    }
}
