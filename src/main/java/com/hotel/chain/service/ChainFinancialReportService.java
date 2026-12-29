package com.hotel.chain.service;

import com.hotel.chain.dto.response.ChainFinancialReportDTO;

import java.time.LocalDate;

/**
 * UC29 / ADM05 - Dịch vụ tổng hợp báo cáo tài chính so sánh đa chi nhánh toàn chuỗi.
 */
public interface ChainFinancialReportService {

    ChainFinancialReportDTO generateComparisonReport(
        String periodType,
        Integer month,
        Integer quarter,
        Integer year,
        LocalDate fromDate,
        LocalDate toDate
    );

    byte[] exportComparisonExcel(
        String periodType,
        Integer month,
        Integer quarter,
        Integer year,
        LocalDate fromDate,
        LocalDate toDate
    );
}
