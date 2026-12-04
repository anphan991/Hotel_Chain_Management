package com.hotel.chain.service;

import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.Customer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class UserNotificationServiceTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private UserNotificationService userNotificationService;

    @Test
    @SuppressWarnings("unchecked")
    void notifyBookingEvent_shouldPushPayloadToAuthenticatedUserQueue() {
        Account account = Account.builder()
            .username(" customer1 ")
            .build();
        account.setId(11L);
        Customer customer = Customer.builder()
            .account(account)
            .build();
        customer.setId(21L);
        Booking booking = Booking.builder()
            .bookingCode("BK-20261204-0001")
            .customer(customer)
            .build();
        booking.setId(99L);

        userNotificationService.notifyBookingEvent(
            booking,
            "BOOKING_CONFIRMED",
            "Đặt phòng đã xác nhận",
            "Đơn BK-20261204-0001 đã được xác nhận thanh toán."
        );

        ArgumentCaptor<String> userCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> destCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Object> payloadCaptor = ArgumentCaptor.forClass(Object.class);

        verify(messagingTemplate).convertAndSendToUser(
            userCaptor.capture(),
            destCaptor.capture(),
            payloadCaptor.capture()
        );

        assertThat(userCaptor.getValue()).isEqualTo("customer1");
        assertThat(destCaptor.getValue()).isEqualTo("/queue/notifications");

        Map<String, Object> payload = (Map<String, Object>) payloadCaptor.getValue();
        assertThat(payload)
            .containsEntry("eventType", "BOOKING_CONFIRMED")
            .containsEntry("title", "Đặt phòng đã xác nhận")
            .containsEntry("message", "Đơn BK-20261204-0001 đã được xác nhận thanh toán.")
            .containsEntry("bookingId", 99L)
            .containsEntry("bookingCode", "BK-20261204-0001")
            .containsEntry("targetUrl", "/customer/bookings/99");
        assertThat(payload.get("timestamp")).isNotNull();
    }

    @Test
    void notifyBookingEvent_shouldNoOpForGuestOrMissingAccount() {
        Customer guestCustomer = Customer.builder().account(null).build();
        guestCustomer.setId(5L);
        Booking guestBooking = Booking.builder()
            .bookingCode("BK-GUEST")
            .customer(guestCustomer)
            .build();
        guestBooking.setId(101L);

        userNotificationService.notifyBookingEvent(null, "BOOKING_CONFIRMED", "Title", "Msg");
        userNotificationService.notifyBookingEvent(guestBooking, "BOOKING_CONFIRMED", "Title", "Msg");

        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void notifyBookingEvent_shouldSwallowBrokerExceptions() {
        Account account = Account.builder().username("customer1").build();
        account.setId(11L);
        Customer customer = Customer.builder().account(account).build();
        customer.setId(7L);
        Booking booking = Booking.builder()
            .bookingCode("BK-ERR")
            .customer(customer)
            .build();
        booking.setId(120L);

        doThrow(new RuntimeException("Broker offline"))
            .when(messagingTemplate)
            .convertAndSendToUser(anyString(), anyString(), any());

        assertThatCode(() -> userNotificationService.notifyBookingEvent(
            booking,
            "BOOKING_CHECKED_IN",
            "Check-in",
            "Đã nhận phòng"
        )).doesNotThrowAnyException();
    }
}
