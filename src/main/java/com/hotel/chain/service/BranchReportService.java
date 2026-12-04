package com.hotel.chain.service;

import com.hotel.chain.dto.response.BranchReportResponseDTO;

public interface BranchReportService {

    /**
     * Tổng hợp báo cáo doanh thu và công suất phòng của một chi nhánh trong tháng.
     *
     * @param branchId chi nhánh cần báo cáo
     * @param month    tháng (1 - 12)
     * @param year     năm báo cáo
     */
    BranchReportResponseDTO generateBranchReport(Long branchId, int month, int year);
}
