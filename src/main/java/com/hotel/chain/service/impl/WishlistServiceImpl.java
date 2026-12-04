package com.hotel.chain.service.impl;

import com.hotel.chain.dto.response.RoomTypeDetailDTO;
import com.hotel.chain.dto.response.WishlistItemDTO;
import com.hotel.chain.dto.response.WishlistToggleResponseDTO;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.entity.Wishlist;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.repository.CustomerRepository;
import com.hotel.chain.repository.RoomTypeRepository;
import com.hotel.chain.repository.WishlistRepository;
import com.hotel.chain.service.RoomSearchService;
import com.hotel.chain.service.WishlistService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
public class WishlistServiceImpl implements WishlistService {

    private final WishlistRepository wishlistRepository;
    private final CustomerRepository customerRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final RoomSearchService roomSearchService;

    public WishlistServiceImpl(
        WishlistRepository wishlistRepository,
        CustomerRepository customerRepository,
        RoomTypeRepository roomTypeRepository,
        RoomSearchService roomSearchService
    ) {
        this.wishlistRepository = wishlistRepository;
        this.customerRepository = customerRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.roomSearchService = roomSearchService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WishlistItemDTO> getWishlistItems(Long authenticatedAccountId) {
        if (authenticatedAccountId == null) {
            return Collections.emptyList();
        }
        Optional<Customer> customerOpt = customerRepository.findByAccountId(authenticatedAccountId);
        if (customerOpt.isEmpty()) {
            return Collections.emptyList();
        }

        List<Wishlist> entries = wishlistRepository.findDetailedByCustomerIdOrderByCreatedAtDesc(customerOpt.get().getId());
        if (entries.isEmpty()) {
            return Collections.emptyList();
        }

        LocalDate defaultCheckIn = LocalDate.now().plusDays(1);
        LocalDate defaultCheckOut = defaultCheckIn.plusDays(1);

        List<WishlistItemDTO> items = new ArrayList<>(entries.size());
        for (Wishlist entry : entries) {
            WishlistItemDTO dto = buildWishlistItemDto(entry.getRoomType().getId(), defaultCheckIn, defaultCheckOut, entry.getCreatedAt());
            if (dto != null) {
                items.add(dto);
            }
        }
        return items;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> getWishlistRoomTypeIds(Long authenticatedAccountId) {
        if (authenticatedAccountId == null) {
            return Collections.emptyList();
        }
        return customerRepository.findByAccountId(authenticatedAccountId)
            .map(cust -> wishlistRepository.findRoomTypeIdsByCustomerId(cust.getId()))
            .orElse(Collections.emptyList());
    }

    @Override
    @Transactional
    public WishlistToggleResponseDTO toggleWishlist(Long roomTypeId, Long authenticatedAccountId) {
        if (authenticatedAccountId == null) {
            throw new IllegalStateException("Vui lòng đăng nhập để sử dụng danh sách phòng yêu thích.");
        }
        if (roomTypeId == null) {
            throw new IllegalArgumentException("Thiếu mã hạng phòng cần cập nhật danh sách yêu thích.");
        }

        Customer customer = customerRepository.findByAccountId(authenticatedAccountId)
            .orElseThrow(() -> new IllegalStateException("Tài khoản hiện tại chưa có hồ sơ khách hàng để lưu Wishlist."));

        RoomType roomType = roomTypeRepository.findByIdAndIsActiveTrue(roomTypeId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hạng phòng hoặc hạng phòng đang ngừng kinh doanh."));

        Optional<Wishlist> existingOpt = wishlistRepository.findByCustomerIdAndRoomTypeId(customer.getId(), roomTypeId);
        boolean inWishlist;
        WishlistItemDTO itemDto = null;
        String message;

        if (existingOpt.isPresent()) {
            wishlistRepository.delete(existingOpt.get());
            wishlistRepository.flush();
            inWishlist = false;
            message = "Đã bỏ lưu khỏi danh sách yêu thích";
        } else {
            Wishlist saved = wishlistRepository.save(Wishlist.builder()
                .customer(customer)
                .roomType(roomType)
                .build());
            inWishlist = true;
            message = "Đã thêm vào danh sách yêu thích";
            LocalDate defaultCheckIn = LocalDate.now().plusDays(1);
            itemDto = buildWishlistItemDto(roomTypeId, defaultCheckIn, defaultCheckIn.plusDays(1), saved.getCreatedAt());
        }

        long totalCount = wishlistRepository.findRoomTypeIdsByCustomerId(customer.getId()).size();
        return WishlistToggleResponseDTO.builder()
            .roomTypeId(roomTypeId)
            .inWishlist(inWishlist)
            .totalCount(totalCount)
            .message(message)
            .item(itemDto)
            .build();
    }

    @Override
    @Transactional
    public List<WishlistItemDTO> syncWishlist(List<Long> roomTypeIds, Long authenticatedAccountId) {
        if (authenticatedAccountId == null || roomTypeIds == null || roomTypeIds.isEmpty()) {
            return getWishlistItems(authenticatedAccountId);
        }

        Optional<Customer> customerOpt = customerRepository.findByAccountId(authenticatedAccountId);
        if (customerOpt.isEmpty()) {
            return Collections.emptyList();
        }
        Customer customer = customerOpt.get();

        List<Long> existingIds = wishlistRepository.findRoomTypeIdsByCustomerId(customer.getId());
        java.util.Set<Long> knownIds = new java.util.HashSet<>(existingIds);

        for (Long rawId : roomTypeIds) {
            if (rawId == null || rawId <= 0 || !knownIds.add(rawId)) {
                continue;
            }
            roomTypeRepository.findByIdAndIsActiveTrue(rawId).ifPresent(roomType ->
                wishlistRepository.save(Wishlist.builder()
                    .customer(customer)
                    .roomType(roomType)
                    .build())
            );
        }
        wishlistRepository.flush();
        return getWishlistItems(authenticatedAccountId);
    }

    private WishlistItemDTO buildWishlistItemDto(
        Long roomTypeId,
        LocalDate checkIn,
        LocalDate checkOut,
        LocalDateTime addedAt
    ) {
        try {
            RoomTypeDetailDTO detail = roomSearchService.getRoomTypeDetail(roomTypeId, checkIn, checkOut, 1);
            return WishlistItemDTO.builder()
                .roomTypeId(detail.getId())
                .typeCode(detail.getTypeCode())
                .typeName(detail.getTypeName())
                .branchId(detail.getBranchId())
                .branchName(detail.getBranchName())
                .branchCity(detail.getBranchCity())
                .basePrice(detail.getBasePrice())
                .effectivePrice(detail.getEffectivePrice())
                .hasSeasonalPrice(detail.isHasSeasonalPrice())
                .seasonalPriceName(detail.getSeasonalPriceName())
                .areaM2(detail.getAreaM2())
                .maxCapacity(detail.getMaxCapacity())
                .numBeds(detail.getNumBeds())
                .primaryImageUrl(detail.getPrimaryImageUrl())
                .averageRating(detail.getAverageRating())
                .reviewCount(detail.getReviewCount())
                .availableRoomCount(detail.getAvailableRoomCount())
                .amenities(detail.getAmenities())
                .addedAt(addedAt)
                .build();
        } catch (ResourceNotFoundException ex) {
            return null;
        }
    }
}
