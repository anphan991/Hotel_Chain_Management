package com.hotel.chain.controller.web.admin;

import com.hotel.chain.dto.response.ChainDashBoardResponseDTO;
import com.hotel.chain.entity.enums.ReviewStatus;
import com.hotel.chain.repository.AccountRepository;
import com.hotel.chain.repository.AmenityRepository;
import com.hotel.chain.repository.ServiceCategoryRepository;
import com.hotel.chain.service.ChainDashBoardService;
import com.hotel.chain.service.ReviewModerationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.YearMonth;

/**
 * UC23 / ADM01 - Executive Dashboard tổng quan toàn chuỗi cho Admin (/admin/dashboard).
 * Số liệu vĩ mô, xếp hạng chi nhánh và đơn mới do {@link ChainDashBoardService} tổng hợp.
 */
@Controller
@RequestMapping("/admin/dashboard")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final AccountRepository accountRepository;
    private final AmenityRepository amenityRepository;
    private final ServiceCategoryRepository serviceCategoryRepository;
    private final ReviewModerationService reviewModerationService;
    private final ChainDashBoardService chainDashBoardService;

    @GetMapping({"", "/"})
    public String showDashboard(Model model) {
        YearMonth currentPeriod = YearMonth.now();
        ChainDashBoardResponseDTO chainOverview =
            chainDashBoardService.getChainOverview(currentPeriod.getMonthValue(), currentPeriod.getYear());

        model.addAttribute("chainOverview", chainOverview);
        model.addAttribute("currentMonth", currentPeriod.getMonthValue());
        model.addAttribute("currentYear", currentPeriod.getYear());

        // Thẻ KPI danh mục & kiểm duyệt (giữ nguyên từ dashboard sẵn có).
        model.addAttribute("totalAccounts", accountRepository.count());
        model.addAttribute("totalAmenities", amenityRepository.count());
        model.addAttribute("totalCategories", serviceCategoryRepository.count());
        model.addAttribute("pendingReviewsCount",
            reviewModerationService.countByStatus(ReviewStatus.PENDING.name()));

        model.addAttribute("pageTitle", "Quản trị hệ thống (Admin)");
        return "admin/dashboard";
    }
}
