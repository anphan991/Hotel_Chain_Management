package com.hotel.chain.controller.web.manager;

import com.hotel.chain.dto.request.BranchReportRequest;
import com.hotel.chain.dto.response.BranchReportResponseDTO;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.BranchReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Controller
@RequestMapping("/manager/reports")
@PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
@RequiredArgsConstructor
public class ManagerReportController {

    private static final DateTimeFormatter DAY_LABEL = DateTimeFormatter.ofPattern("dd/MM");

    private final BranchReportService branchReportService;
    private final HotelBranchRepository branchRepository;
    private final com.hotel.chain.service.BranchReportExcelExporter excelExporter;

    @GetMapping("/revenue/export")
    public org.springframework.http.ResponseEntity<byte[]> exportRevenueReport(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @Valid @ModelAttribute BranchReportRequest request,
        BindingResult bindingResult,
        @RequestParam(value = "branchId", required = false) Long requestedBranchId
    ) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);
        normalizePeriodIfInvalid(request, bindingResult);

        BranchReportResponseDTO report = branchReportService.generateBranchReport(
            branchId, request.getMonth(), request.getYear());
        byte[] xlsxBytes = excelExporter.exportMonthlyReport(
            report, org.springframework.context.i18n.LocaleContextHolder.getLocale());

        Object rawBranchId = report.getBranchId();
        long exportBranchId = rawBranchId instanceof Number number
            ? number.longValue()
            : (branchId != null ? branchId : 0L);

        String filename = String.format(
            "branch-report-%d-%d-%02d.xlsx",
            exportBranchId,
            request.getYear(),
            request.getMonth()
        );

        return org.springframework.http.ResponseEntity.ok()
            .contentType(org.springframework.http.MediaType.parseMediaType(
                com.hotel.chain.service.BranchReportExcelExporter.XLSX_MEDIA_TYPE))
            .header(
                org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + filename + "\"")
            .body(xlsxBytes);
    }

    private boolean normalizePeriodIfInvalid(BranchReportRequest request, BindingResult bindingResult) {
        if (bindingResult.hasErrors() || request.getMonth() == null || request.getYear() == null) {
            LocalDate now = LocalDate.now();
            request.setMonth(now.getMonthValue());
            request.setYear(now.getYear());
            return true;
        }
        return false;
    }

    @GetMapping({"", "/", "/revenue"})
    public String revenueReport(
        @AuthenticationPrincipal CustomUserDetails userDetails,
        @Valid @ModelAttribute("reportRequest") BranchReportRequest request,
        BindingResult bindingResult,
        @RequestParam(value = "branchId", required = false) Long requestedBranchId,
        Model model
    ) {
        Long branchId = resolveBranchId(userDetails, requestedBranchId);
        List<HotelBranch> allBranches = branchRepository.findByIsActiveTrueOrderByStarRatingDescIdAsc();
        boolean canSwitchBranch = userDetails == null || userDetails.getBranchId() == null;

        if (normalizePeriodIfInvalid(request, bindingResult)) {
            model.addAttribute("errorMessage", "Tháng/năm không hợp lệ. Đã hiển thị báo cáo của tháng hiện tại.");
        }

        BranchReportResponseDTO report = branchReportService.generateBranchReport(
            branchId, request.getMonth(), request.getYear());

        model.addAttribute("report", report);
        model.addAttribute("branchId", branchId);
        model.addAttribute("branchName", report.getBranchName());
        model.addAttribute("allBranches", allBranches);
        model.addAttribute("canSwitchBranch", canSwitchBranch);
        model.addAttribute("pageTitle", "Báo cáo doanh thu chi nhánh");

        // Dữ liệu cho Chart.js: chỉ đẩy primitive list để tránh lỗi serialize LocalDate.
        model.addAttribute("dailyLabels", report.getDailyRevenue().stream()
            .map(point -> point.getDate().format(DAY_LABEL))
            .toList());
        model.addAttribute("dailyRoomRevenue", report.getDailyRevenue().stream()
            .map(BranchReportResponseDTO.DailyRevenuePoint::getRoomRevenue)
            .toList());
        model.addAttribute("dailyServiceRevenue", report.getDailyRevenue().stream()
            .map(BranchReportResponseDTO.DailyRevenuePoint::getServiceRevenue)
            .toList());
        model.addAttribute("breakdownLabels", report.getRevenueBreakdown().stream()
            .map(BranchReportResponseDTO.RevenueShare::getLabel)
            .toList());
        model.addAttribute("breakdownValues", report.getRevenueBreakdown().stream()
            .map(BranchReportResponseDTO.RevenueShare::getAmount)
            .toList());
        model.addAttribute("occupancyLabels", report.getOccupancyByRoomType().stream()
            .map(BranchReportResponseDTO.RoomTypeOccupancy::getRoomTypeName)
            .toList());
        model.addAttribute("occupancyValues", report.getOccupancyByRoomType().stream()
            .map(BranchReportResponseDTO.RoomTypeOccupancy::getOccupancyRate)
            .toList());

        return "manager/revenue/report";
    }

    private Long resolveBranchId(CustomUserDetails userDetails, Long requestedBranchId) {
        if (userDetails != null && userDetails.getBranchId() != null) {
            return userDetails.getBranchId();
        }
        if (requestedBranchId != null) {
            return requestedBranchId;
        }
        return branchRepository.findByIsActiveTrueOrderByStarRatingDescIdAsc().stream()
            .findFirst()
            .map(HotelBranch::getId)
            .orElse(1L);
    }
}
