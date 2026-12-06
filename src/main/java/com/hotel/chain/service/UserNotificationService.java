package com.hotel.chain.service;

import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.repository.AccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Đẩy thông báo cá nhân thời gian thực qua WebSocket STOMP (/user/queue/notifications)
 * cho khách hàng và bộ phận buồng phòng đang đăng nhập.
 */
@Service
public class UserNotificationService {

    private static final Logger log = LoggerFactory.getLogger(UserNotificationService.class);

    private final SimpMessagingTemplate messagingTemplate;
    private final AccountRepository accountRepository;

    public UserNotificationService(
        SimpMessagingTemplate messagingTemplate,
        AccountRepository accountRepository
    ) {
        this.messagingTemplate = messagingTemplate;
        this.accountRepository = accountRepository;
    }

    public void notifyBookingEvent(
        Booking booking,
        String eventType,
        String title,
        String message
    ) {
        if (booking == null || booking.getCustomer() == null) {
            return;
        }
        Account account = booking.getCustomer().getAccount();
        if (account == null || !StringUtils.hasText(account.getUsername())) {
            return;
        }

        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("eventType", eventType);
            payload.put("title", title);
            payload.put("message", message);
            payload.put("bookingId", booking.getId());
            payload.put("bookingCode", booking.getBookingCode());
            payload.put(
                "targetUrl",
                booking.getId() != null ? ("/customer/bookings/" + booking.getId()) : "/customer/bookings"
            );
            payload.put("timestamp", LocalDateTime.now().toString());

            messagingTemplate.convertAndSendToUser(
                account.getUsername().trim(),
                "/queue/notifications",
                payload
            );
        } catch (Exception ex) {
            log.debug("Bỏ qua lỗi gửi WebSocket cá nhân cho đơn {}: {}", booking.getBookingCode(), ex.getMessage());
        }
    }

    public void notifyHousekeepersRoomNeedsCleaning(Room room) {
        if (room == null || room.getBranch() == null || room.getBranch().getId() == null) {
            return;
        }
        Long branchId = room.getBranch().getId();
        List<Account> housekeepers = accountRepository.findByBranchIdAndRoleInOrderByFullNameAscIdAsc(
            branchId, List.of(Role.ROLE_HOUSEKEEPER));
        if (housekeepers.isEmpty()) {
            return;
        }

        Map<String, Object> payload = buildCleaningPayload(
            room.getId(),
            room.getRoomNumber(),
            room.getFloorNum(),
            room.getRoomType() != null ? room.getRoomType().getTypeName() : null,
            room.getCleaningStatus() != null ? room.getCleaningStatus().name() : "DIRTY",
            LocalDateTime.now()
        );

        List<String> usernames = housekeepers.stream()
            .filter(a -> Boolean.TRUE.equals(a.getIsActive()) && StringUtils.hasText(a.getUsername()))
            .map(a -> a.getUsername().trim())
            .toList();
        if (usernames.isEmpty()) {
            return;
        }

        Runnable deliver = () -> {
            for (String username : usernames) {
                try {
                    messagingTemplate.convertAndSendToUser(username, "/queue/notifications", payload);
                } catch (Exception ex) {
                    log.debug("Bỏ qua lỗi gửi thông báo buồng phòng cho {}: {}", username, ex.getMessage());
                }
            }
        };

        if (TransactionSynchronizationManager.isActualTransactionActive()
            && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deliver.run();
                }
            });
        } else {
            deliver.run();
        }
    }

    public static Map<String, Object> buildCleaningPayload(
        Long roomId,
        String roomNumber,
        Integer floorNum,
        String roomTypeName,
        String cleaningStatus,
        LocalDateTime timestamp
    ) {
        String safeRoom = StringUtils.hasText(roomNumber) ? roomNumber.trim() : "";
        String safeStatus = StringUtils.hasText(cleaningStatus) ? cleaningStatus.trim() : "DIRTY";
        String safeType = StringUtils.hasText(roomTypeName) ? roomTypeName.trim() : "Phòng";
        int floor = floorNum != null ? floorNum : 1;

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("notificationId", "cleaning_" + roomId + "_" + safeStatus);
        payload.put("eventType", "ROOM_NEEDS_CLEANING");
        payload.put("title", "Phòng " + safeRoom + " cần dọn dẹp");
        payload.put("message", safeType + " (Tầng " + floor + ") đang chờ buồng phòng xử lý.");
        payload.put("roomNumber", safeRoom);
        payload.put("floorNum", floor);
        payload.put("roomTypeName", safeType);
        payload.put("cleaningStatus", safeStatus);
        payload.put("targetUrl", "/housekeeping/dashboard");
        if (timestamp != null) {
            payload.put("timestamp", timestamp.toString());
        }
        return payload;
    }
}
