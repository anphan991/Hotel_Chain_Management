package com.hotel.chain.service.impl;

import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.BookingDetail;
import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.CleaningStatus;
import com.hotel.chain.entity.enums.RoomStatus;
import com.hotel.chain.exception.FrontOfficeOperationException;
import com.hotel.chain.repository.BookingRepository;
import com.hotel.chain.repository.RoomRepository;
import com.hotel.chain.service.RoomGridService;
import com.hotel.chain.service.RoomRealtimeService;
import com.hotel.chain.service.UserNotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class RoomGridServiceImpl implements RoomGridService {
    private final RoomRepository rooms;
    private final BookingRepository bookings;
    private final RoomRealtimeService realtime;
    private final UserNotificationService userNotificationService;

    public RoomGridServiceImpl(
        RoomRepository rooms,
        BookingRepository bookings,
        RoomRealtimeService realtime,
        UserNotificationService userNotificationService
    ) {
        this.rooms = rooms;
        this.bookings = bookings;
        this.realtime = realtime;
        this.userNotificationService = userNotificationService;
    }

    @Transactional(readOnly = true)
    @Override
    public Map<Integer, List<RoomCard>> roomsByFloor(Long branchId) {
        Map<Long, BookingDetail> activeDetails = new HashMap<>();
        LocalDate today = LocalDate.now();
        for (BookingStatus status : List.of(BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN)) {
            for (Booking booking : bookings.findByBranchIdAndStatus(branchId, status)) {
                if (status == BookingStatus.CONFIRMED
                    && (booking.getCheckInDate().isAfter(today) || !booking.getCheckOutDate().isAfter(today))) continue;
                for (BookingDetail detail : booking.getBookingDetails()) {
                    if (detail.getRoom() != null && !"CANCELLED".equals(detail.getStatus())) {
                        activeDetails.put(detail.getRoom().getId(), detail);
                    }
                }
            }
        }
        Map<Integer, List<RoomCard>> floors = new LinkedHashMap<>();
        for (Room room : rooms.findByBranchIdWithRoomType(branchId)) {
            BookingDetail detail = activeDetails.get(room.getId());
            boolean occupied = room.getStatus() == RoomStatus.OCCUPIED;
            boolean reserved = room.getStatus() == RoomStatus.RESERVED;
            boolean confirmed = detail != null && detail.getBooking().getStatus() == BookingStatus.CONFIRMED;
            String displayedStatus = room.getStatus() == RoomStatus.AVAILABLE
                && room.getCleaningStatus() == CleaningStatus.CLEAN && confirmed
                ? RoomStatus.RESERVED.name() : room.getStatus().name();
            String guest = detail != null && (occupied || reserved || displayedStatus.equals(RoomStatus.RESERVED.name()))
                ? detail.getBooking().getCustomer().getFullName() : null;
            String label = displayedStatus.equals(RoomStatus.RESERVED.name()) ? "Đã đặt" : label(room);
            RoomCard card = new RoomCard(room.getId(), room.getRoomNumber(), room.getFloorNum(),
                room.getRoomType().getTypeName(), displayedStatus, room.getCleaningStatus().name(),
                label, guest, detail != null ? detail.getBooking().getId() : null,
                detail != null ? detail.getId() : null);
            floors.computeIfAbsent(room.getFloorNum(), ignored -> new java.util.ArrayList<>()).add(card);
        }
        return floors;
    }

    private static String label(Room room) {
        if (room.getStatus() == RoomStatus.MAINTENANCE) return "Bảo trì";
        if (room.getStatus() == RoomStatus.OCCUPIED) return "Đang ở";
        if (room.getCleaningStatus() == CleaningStatus.CLEANING) return "Đang dọn";
        if (room.getCleaningStatus() == CleaningStatus.DIRTY) return "Cần dọn";
        if (room.getStatus() == RoomStatus.RESERVED) return "Đã đặt";
        return "Sẵn sàng";
    }

    @Transactional(readOnly = true)
    @Override
    public List<CleaningRoom> roomsAwaitingCleaning(Long branchId) {
        return rooms.findByBranchIdWithRoomType(branchId).stream()
            .filter(RoomGridServiceImpl::isAwaitingCleaning)
            .map(room -> new CleaningRoom(room.getId(), room.getRoomNumber(),
                room.getFloorNum(), room.getRoomType().getTypeName(), room.getCleaningStatus().name()))
            .toList();
    }

    @Transactional
    @Override
    public void markClean(Long branchId, Long roomId) {
        Room room = rooms.findByIdAndBranchIdForUpdate(roomId, branchId)
            .orElseThrow(() -> new FrontOfficeOperationException("Không tìm thấy phòng tại chi nhánh hiện tại."));
        if (!isAwaitingCleaning(room)) {
            throw new FrontOfficeOperationException("Chỉ có thể hoàn tất dọn phòng đang chờ dọn.");
        }
        room.setCleaningStatus(CleaningStatus.CLEAN);
        rooms.save(room);
        realtime.roomChanged(room, null);
    }

    @Transactional
    @Override
    public void markDirty(Long branchId, Long roomId) {
        if (branchId == null) {
            throw new FrontOfficeOperationException("Tài khoản chưa được gán chi nhánh.");
        }
        Room room = rooms.findByIdAndBranchIdForUpdate(roomId, branchId)
            .orElseThrow(() -> new FrontOfficeOperationException("Không tìm thấy phòng tại chi nhánh hiện tại."));
        if (room.getStatus() == RoomStatus.OCCUPIED) {
            throw new FrontOfficeOperationException("Phòng đang có khách lưu trú, không thể báo dọn trả phòng.");
        }
        if (room.getStatus() != RoomStatus.AVAILABLE) {
            throw new FrontOfficeOperationException("Chỉ có thể báo cần dọn cho phòng đang ở trạng thái sẵn sàng.");
        }
        if (room.getCleaningStatus() != CleaningStatus.CLEAN) {
            throw new FrontOfficeOperationException("Phòng đã nằm trong danh sách chờ dọn.");
        }
        room.setCleaningStatus(CleaningStatus.DIRTY);
        rooms.save(room);
        realtime.roomChanged(room, null);
        userNotificationService.notifyHousekeepersRoomNeedsCleaning(room);
    }

    private static boolean isAwaitingCleaning(Room room) {
        return room.getStatus() == RoomStatus.AVAILABLE
            && (room.getCleaningStatus() == CleaningStatus.DIRTY || room.getCleaningStatus() == CleaningStatus.CLEANING);
    }
}
