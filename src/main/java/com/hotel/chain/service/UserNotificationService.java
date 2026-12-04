package com.hotel.chain.service;

import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Booking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Đẩy thông báo cá nhân thời gian thực qua WebSocket STOMP (/user/queue/notifications)
 * cho khách hàng đang đăng nhập (REQ-019 AC-019.2).
 */
@Service
public class UserNotificationService {

    private static final Logger log = LoggerFactory.getLogger(UserNotificationService.class);

    private final SimpMessagingTemplate messagingTemplate;

    public UserNotificationService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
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
}
