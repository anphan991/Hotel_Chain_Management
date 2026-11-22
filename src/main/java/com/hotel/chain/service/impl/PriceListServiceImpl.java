package com.hotel.chain.service.impl;

import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.PriceList;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.repository.PriceListRepository;
import com.hotel.chain.repository.RoomTypeRepository;
import com.hotel.chain.service.PriceListService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class PriceListServiceImpl implements PriceListService {

    private final PriceListRepository priceListRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final HotelBranchRepository branchRepository;

    @Override
    @Transactional(readOnly = true)
    public List<PriceList> getPriceListsByBranch(Long branchId) {
        return priceListRepository.findByBranchIdWithRoomType(branchId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PriceList> getPriceListsByRoomType(Long roomTypeId) {
        return priceListRepository.findByRoomTypeIdAndIsActiveTrueOrderByStartDateAsc(roomTypeId);
    }

    @Override
    public PriceList savePriceList(Long branchId, com.hotel.chain.dto.request.PriceListFormRequest form) {
        HotelBranch branch = branchRepository.findById(branchId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chi nhánh ID: " + branchId));

        RoomType roomType = roomTypeRepository.findById(form.getRoomTypeId())
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy loại phòng ID: " + form.getRoomTypeId()));

        PriceList priceList;
        if (form.getId() != null) {
            priceList = priceListRepository.findById(form.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bảng giá ID: " + form.getId()));
        } else {
            priceList = new PriceList();
            priceList.setBranch(branch);
        }

        priceList.setRoomType(roomType);
        priceList.setPriceName(form.getPriceName().trim());
        priceList.setStartDate(form.getStartDate());
        priceList.setEndDate(form.getEndDate());
        priceList.setPrice(form.getPrice());
        priceList.setIsActive(form.getIsActive() != null ? form.getIsActive() : true);

        return priceListRepository.save(priceList);
    }

    @Override
    public void togglePriceListStatus(Long id) {
        PriceList pl = priceListRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bảng giá"));
        pl.setIsActive(!Boolean.TRUE.equals(pl.getIsActive()));
        priceListRepository.save(pl);
    }

    @Override
    public void deletePriceList(Long id) {
        priceListRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal calculateEffectivePrice(Long roomTypeId, LocalDate targetDate) {
        RoomType roomType = roomTypeRepository.findById(roomTypeId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy loại phòng ID: " + roomTypeId));

        List<PriceList> seasonalPrices = priceListRepository.findEffectivePricesForDate(roomTypeId, targetDate);
        if (!seasonalPrices.isEmpty()) {
            return seasonalPrices.get(0).getPrice(); // Trả về giá mùa vụ cao nhất / ưu tiên
        }

        return roomType.getBasePrice(); // Mặc định trả về giá gốc
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal calculateTotalPrice(Long roomTypeId, LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
            return BigDecimal.ZERO;
        }

        BigDecimal total = BigDecimal.ZERO;
        LocalDate current = checkIn;
        while (current.isBefore(checkOut)) {
            total = total.add(calculateEffectivePrice(roomTypeId, current));
            current = current.plusDays(1);
        }
        return total;
    }
}
