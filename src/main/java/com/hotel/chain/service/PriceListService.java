package com.hotel.chain.service;

import com.hotel.chain.dto.request.PriceListFormRequest;
import com.hotel.chain.entity.PriceList;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface PriceListService {

    List<PriceList> getPriceListsByBranch(Long branchId);

    List<PriceList> getPriceListsByRoomType(Long roomTypeId);

    PriceList savePriceList(Long branchId, PriceListFormRequest form);

    default void togglePriceListStatus(Long id) {
        throw new UnsupportedOperationException("Yêu cầu branchId để đổi trạng thái bảng giá.");
    }

    void togglePriceListStatus(Long branchId, Long id);

    default void deletePriceList(Long id) {
        throw new UnsupportedOperationException("Yêu cầu branchId để xóa bảng giá.");
    }

    void deletePriceList(Long branchId, Long id);

    /**
     * BÀN GIAO CHO THÀNH VIÊN B:
     * Tính mức giá hiệu lực của loại phòng vào một ngày cụ thể.
     * Nếu có giá mùa vụ active -> trả về giá mùa vụ.
     * Nếu không -> trả về giá gốc basePrice của RoomType.
     */
    BigDecimal calculateEffectivePrice(Long roomTypeId, LocalDate targetDate);

    /**
     * Tính tổng tiền phòng cho một khoảng lưu trú [checkIn, checkOut).
     */
    BigDecimal calculateTotalPrice(Long roomTypeId, LocalDate checkIn, LocalDate checkOut);
}
