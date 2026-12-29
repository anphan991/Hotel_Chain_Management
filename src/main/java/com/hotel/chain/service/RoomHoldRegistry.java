package com.hotel.chain.service;

import com.hotel.chain.dto.response.BookingPricingQuoteDTO;
import com.hotel.chain.mapper.BookingMapper;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bộ lưu trữ dùng chung các phiên giữ phòng tạm 15 phút (Bước 1)
 * giúp đồng bộ phòng đang giữ giữa luồng đặt online và quầy lễ tân walk-in.
 */
@Component
public class RoomHoldRegistry {

    private final Map<String, HoldSessionRecord> activeHolds = new ConcurrentHashMap<>();
    private final Object holdLock = new Object();

    public Object getLock() {
        return holdLock;
    }

    public void put(String holdSessionId, HoldSessionRecord record) {
        synchronized (holdLock) {
            purgeExpiredLocked();
            activeHolds.put(holdSessionId, record);
        }
    }

    public HoldSessionRecord get(String holdSessionId) {
        synchronized (holdLock) {
            purgeExpiredLocked();
            return activeHolds.get(holdSessionId);
        }
    }

    public HoldSessionRecord remove(String holdSessionId) {
        synchronized (holdLock) {
            purgeExpiredLocked();
            return activeHolds.remove(holdSessionId);
        }
    }

    public Set<Long> getHeldRoomIdsOverlappingForRoomType(Long roomTypeId, LocalDate checkIn, LocalDate checkOut) {
        if (roomTypeId == null || checkIn == null || checkOut == null) {
            return Set.of();
        }
        synchronized (holdLock) {
            purgeExpiredLocked();
            Set<Long> held = new HashSet<>();
            for (HoldSessionRecord record : activeHolds.values()) {
                if (!roomTypeId.equals(record.roomTypeId())) {
                    continue;
                }
                if (overlaps(record.checkInDate(), record.checkOutDate(), checkIn, checkOut)) {
                    held.addAll(record.lockedRoomIds());
                }
            }
            return held;
        }
    }

    public Set<Long> getHeldRoomIdsOverlappingForBranch(Long branchId, LocalDate checkIn, LocalDate checkOut) {
        if (branchId == null || checkIn == null || checkOut == null) {
            return Set.of();
        }
        synchronized (holdLock) {
            purgeExpiredLocked();
            Set<Long> held = new HashSet<>();
            for (HoldSessionRecord record : activeHolds.values()) {
                if (!branchId.equals(record.branchId())) {
                    continue;
                }
                if (overlaps(record.checkInDate(), record.checkOutDate(), checkIn, checkOut)) {
                    held.addAll(record.lockedRoomIds());
                }
            }
            return held;
        }
    }

    public void purgeExpired() {
        synchronized (holdLock) {
            purgeExpiredLocked();
        }
    }

    private void purgeExpiredLocked() {
        LocalDateTime now = LocalDateTime.now();
        activeHolds.entrySet().removeIf(entry -> !entry.getValue().expiresAt().isAfter(now));
    }

    private static boolean overlaps(LocalDate start1, LocalDate end1, LocalDate start2, LocalDate end2) {
        return !(end1.compareTo(start2) <= 0 || start1.compareTo(end2) >= 0);
    }

    public record HoldSessionRecord(
        String holdSessionId,
        Long ownerAccountId,
        Long branchId,
        String branchName,
        Long roomTypeId,
        String roomTypeName,
        Integer quantity,
        Integer numGuests,
        List<Long> lockedRoomIds,
        List<String> lockedRoomNumbers,
        LocalDate checkInDate,
        LocalDate checkOutDate,
        long totalNights,
        boolean memberApplied,
        BigDecimal nightlyPrice,
        BigDecimal totalAmount,
        BigDecimal requiredDeposit,
        BookingPricingQuoteDTO pricingQuote,
        LocalDateTime expiresAt
    ) {
        public BookingMapper.HoldSnapshot toSnapshot() {
            return new BookingMapper.HoldSnapshot(
                holdSessionId,
                branchId,
                branchName,
                roomTypeId,
                roomTypeName,
                quantity,
                numGuests,
                lockedRoomIds,
                lockedRoomNumbers,
                checkInDate,
                checkOutDate,
                totalNights,
                nightlyPrice,
                totalAmount,
                requiredDeposit,
                pricingQuote,
                expiresAt
            );
        }
    }
}
