package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.PriceListFormRequest;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.PriceList;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.mapper.RoomTypeMapper;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.repository.PriceListRepository;
import com.hotel.chain.repository.RoomTypeRepository;
import com.hotel.chain.service.PriceListService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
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
    private final RoomTypeMapper roomTypeMapper;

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
    public PriceList savePriceList(Long branchId, PriceListFormRequest form) {
        HotelBranch branch = branchRepository.findById(branchId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chi nhánh ID: " + branchId));

        RoomType roomType = roomTypeRepository.findById(form.getRoomTypeId())
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy loại phòng ID: " + form.getRoomTypeId()));
        if (roomType.getBranch() == null || !roomType.getBranch().getId().equals(branchId)) {
            throw new AccessDeniedException("Không có quyền thiết lập bảng giá cho hạng phòng của chi nhánh khác.");
        }

        PriceList priceList;
        if (form.getId() != null) {
            priceList = priceListRepository.findById(form.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bảng giá ID: " + form.getId()));
            if (priceList.getBranch() == null || !priceList.getBranch().getId().equals(branchId)) {
                throw new AccessDeniedException("Không có quyền chỉnh sửa bảng giá của chi nhánh khác.");
            }
            roomTypeMapper.updatePriceList(priceList, roomType, form);
        } else {
            priceList = roomTypeMapper.toNewPriceList(branch, roomType, form);
        }

        return priceListRepository.save(priceList);
    }

    @Override
    public void togglePriceListStatus(Long branchId, Long id) {
        PriceList pl = priceListRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bảng giá"));
        if (pl.getBranch() == null || !pl.getBranch().getId().equals(branchId)) {
            throw new AccessDeniedException("Không có quyền thay đổi bảng giá của chi nhánh khác.");
        }
        pl.setIsActive(!Boolean.TRUE.equals(pl.getIsActive()));
        priceListRepository.save(pl);
    }

    @Override
    public void deletePriceList(Long branchId, Long id) {
        PriceList pl = priceListRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bảng giá"));
        if (pl.getBranch() == null || !pl.getBranch().getId().equals(branchId)) {
            throw new AccessDeniedException("Không có quyền xóa bảng giá của chi nhánh khác.");
        }
        priceListRepository.delete(pl);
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
