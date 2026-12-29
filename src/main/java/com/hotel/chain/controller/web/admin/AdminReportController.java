package com.hotel.chain.controller.web.admin;

import com.hotel.chain.dto.response.BranchFinancialComparisonRowDTO;
import com.hotel.chain.dto.response.ChainFinancialReportDTO;
import com.hotel.chain.service.ChainFinancialReportExcelExporter;
import com.hotel.chain.service.ChainFinancialReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

/**
 * UC29 / ADM05 - Báo cáo tài chính tổng hợp và so sánh đa chi nhánh cho Admin (/admin/reports).
 */
@Controller
@RequestMapping("/admin/reports")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminReportController {

    private final ChainFinancialReportService reportService;

    @GetMapping({"", "/", "/comparison"})
    public String comparisonReport(
        @RequestParam(value = "periodType", required = false, defaultValue = "MONTH") String periodType,
        @RequestParam(value = "month", required = false) Integer month,
        @RequestParam(value = "quarter", required = false) Integer quarter,
        @RequestParam(value = "year", required = false) Integer year,
        @RequestParam(value = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(value = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        Model model
    ) {
        ChainFinancialReportDTO report;
        try {
            report = reportService.generateComparisonReport(periodType, month, quarter, year, fromDate, toDate);
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            report = reportService.generateComparisonReport("MONTH", null, null, null, null, null);
        }

        model.addAttribute("report", report);
        model.addAttribute("branchLabels", report.getRows().stream()
            .map(BranchFinancialComparisonRowDTO::getBranchName)
            .toList());
        model.addAttribute("roomRevenueValues", report.getRows().stream()
            .map(BranchFinancialComparisonRowDTO::getRoomRevenue)
            .toList());
        model.addAttribute("serviceRevenueValues", report.getRows().stream()
            .map(BranchFinancialComparisonRowDTO::getServiceRevenue)
            .toList());
        model.addAttribute("occupancyValues", report.getRows().stream()
            .map(BranchFinancialComparisonRowDTO::getOccupancyRate)
            .toList());
        model.addAttribute("contributionValues", report.getRows().stream()
            .map(BranchFinancialComparisonRowDTO::getContributionPercent)
            .toList());
        model.addAttribute("pageTitle", "Báo cáo tài chính toàn chuỗi");

        return "admin/report/comparison";
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportComparisonExcel(
        @RequestParam(value = "periodType", required = false, defaultValue = "MONTH") String periodType,
        @RequestParam(value = "month", required = false) Integer month,
        @RequestParam(value = "quarter", required = false) Integer quarter,
        @RequestParam(value = "year", required = false) Integer year,
        @RequestParam(value = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(value = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        byte[] xlsxBytes = reportService.exportComparisonExcel(
            periodType, month, quarter, year, fromDate, toDate
        );
        String filename = String.format("utehotel-chain-report-%s.xlsx", LocalDate.now());
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(ChainFinancialReportExcelExporter.XLSX_MEDIA_TYPE))
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
            .body(xlsxBytes);
    }
}
