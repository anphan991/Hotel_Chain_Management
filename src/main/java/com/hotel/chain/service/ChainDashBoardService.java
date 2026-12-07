package com.hotel.chain.service;

import com.hotel.chain.dto.response.ChainDashBoardResponseDTO;

/**
 * UC23 / ADM01 - Tổng hợp báo cáo tổng quan toàn chuỗi (Chain Executive Dashboard).
 */
public interface ChainDashBoardService {

    /**
     * Tổng hợp chỉ số vĩ mô toàn chuỗi, bảng xếp hạng chi nhánh và đơn đặt phòng mới
     * trong kỳ tháng/năm chỉ định.
     *
     * @param month tháng (1 - 12)
     * @param year  năm báo cáo
     */
    ChainDashBoardResponseDTO getChainOverview(int month, int year);
}
