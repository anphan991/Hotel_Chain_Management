package com.hotel.chain.config;

import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.BookingDetail;
import com.hotel.chain.entity.enums.CleaningStatus;
import com.hotel.chain.entity.enums.PaymentMethod;
import com.hotel.chain.entity.enums.RoomStatus;
import com.hotel.chain.repository.AccountRepository;
import com.hotel.chain.repository.BookingDetailRepository;
import com.hotel.chain.repository.BookingRepository;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.repository.RoomRepository;
import com.hotel.chain.security.jwt.JwtTokenProvider;
import com.hotel.chain.service.FrontOfficeWorkflowService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.messaging.simp.user.SimpUserRegistry;

import java.lang.reflect.Type;
import java.util.concurrent.ArrayBlockingQueue;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RoomWebSocketIntegrationTest {
    @LocalServerPort int port;
    @Autowired JwtTokenProvider tokens;
    @Autowired HotelBranchRepository branches;
    @Autowired RoomRepository rooms;
    @Autowired BookingRepository bookings;
    @Autowired BookingDetailRepository details;
    @Autowired AccountRepository accounts;
    @Autowired FrontOfficeWorkflowService workflow;
    @Autowired MockMvc mvc;
    @Autowired SimpUserRegistry users;

    @Test
    void twoReceptionClientsReceiveCheckInCheckOutAndCleaningChanges() throws Exception {
        Long branchId = branches.findByBranchCode("CN-HANOI").orElseThrow().getId();
        Room room = rooms.findByBranchIdAndRoomNumber(branchId, "201").orElseThrow();
        Booking booking = bookings.findByBookingCode("BK-DEMO-CHECKIN").orElseThrow();
        BookingDetail detail = details.findByBookingId(booking.getId()).get(0);
        Long staffId = accounts.findByUsername("reception_hn").orElseThrow().getId();
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
        headers.add(HttpHeaders.COOKIE, tokens.getCookieName() + "="
            + tokens.generateToken("reception_hn", "ROLE_RECEPTIONIST", false));
        String url = "ws://localhost:" + port + "/ws/websocket";
        ConcurrentLinkedQueue<String> transportErrors = new ConcurrentLinkedQueue<>();
        StompSessionHandlerAdapter handler = new StompSessionHandlerAdapter() {
            @Override public void handleTransportError(StompSession session, Throwable exception) {
                transportErrors.add(exception.toString());
            }
            @Override public void handleFrame(StompHeaders headers, Object payload) {
                transportErrors.add("STOMP ERROR: " + String.valueOf(payload));
            }
            @Override public void handleException(StompSession session, StompCommand command,
                                                  StompHeaders headers, byte[] payload, Throwable exception) {
                transportErrors.add("STOMP FRAME: " + exception);
            }
        };

        StompSession first = client.connectAsync(url, headers, handler)
            .get(10, TimeUnit.SECONDS);
        StompSession second = client.connectAsync(url, headers, handler)
            .get(10, TimeUnit.SECONDS);
        try {
            ArrayBlockingQueue<String> receivedFirst = new ArrayBlockingQueue<>(1);
            ArrayBlockingQueue<String> receivedSecond = new ArrayBlockingQueue<>(1);
            subscribe(first, branchId, receivedFirst);
            subscribe(second, branchId, receivedSecond);
            boolean bothSubscribed = false;
            for (int attempt = 0; attempt < 100; attempt++) {
                var user = users.getUser("reception_hn");
                long count = user == null ? 0 : user.getSessions().stream()
                    .flatMap(session -> session.getSubscriptions().stream())
                    .filter(subscription -> subscription.getDestination().equals(
                        "/topic/branch/" + branchId + "/rooms"))
                    .count();
                if (count == 2) { bothSubscribed = true; break; }
                Thread.sleep(50);
            }
            assertThat(bothSubscribed).as("both STOMP subscriptions registered").isTrue();

            workflow.checkIn(branchId, booking.getId(), staffId, "079200000456",
                Map.of(detail.getId(), room.getId()));
            String firstMessage = receivedFirst.poll(10, TimeUnit.SECONDS);
            String secondMessage = receivedSecond.poll(10, TimeUnit.SECONDS);
            assertThat(firstMessage).as("first client, connected=%s, errors=%s", first.isConnected(), transportErrors)
                .contains("\"roomId\":" + room.getId(), "\"newStatus\":\"OCCUPIED\"");
            assertThat(secondMessage).as("second client, connected=%s, errors=%s", second.isConnected(), transportErrors)
                .contains("\"roomId\":" + room.getId(), "\"newStatus\":\"OCCUPIED\"");
            assertThat(rooms.findById(room.getId()).orElseThrow().getStatus()).isEqualTo(RoomStatus.OCCUPIED);

            workflow.checkOut(branchId, booking.getId(), staffId, PaymentMethod.CASH);
            assertThat(receivedFirst.poll(10, TimeUnit.SECONDS))
                .contains("\"roomId\":" + room.getId(), "\"cleaningStatus\":\"CLEANING\"");
            assertThat(receivedSecond.poll(10, TimeUnit.SECONDS))
                .contains("\"roomId\":" + room.getId(), "\"cleaningStatus\":\"CLEANING\"");
            assertThat(rooms.findById(room.getId()).orElseThrow().getCleaningStatus())
                .isEqualTo(CleaningStatus.CLEANING);

            Cookie housekeeperToken = new Cookie(tokens.getCookieName(),
                tokens.generateToken("housekeeper_hn", "ROLE_HOUSEKEEPER", false));
            mvc.perform(post("/housekeeping/rooms/{roomId}/clean", room.getId())
                    .cookie(housekeeperToken).with(csrf()))
                .andExpect(redirectedUrl("/housekeeping/dashboard"))
                .andExpect(flash().attribute("cleaningCompleted", true));
            assertThat(rooms.findById(room.getId()).orElseThrow().getCleaningStatus())
                .isEqualTo(CleaningStatus.CLEAN);
            assertThat(receivedFirst.poll(10, TimeUnit.SECONDS))
                .contains("\"roomId\":" + room.getId(), "\"cleaningStatus\":\"CLEAN\"");
            assertThat(receivedSecond.poll(10, TimeUnit.SECONDS))
                .contains("\"roomId\":" + room.getId(), "\"cleaningStatus\":\"CLEAN\"");
        } finally {
            first.disconnect();
            second.disconnect();
            client.stop();
        }
    }

    @Test
    void housekeeperReceivesRealtimeDirtyAndCleanUpdatesFromManagerAndReception() throws Exception {
        Long branchId = branches.findByBranchCode("CN-HANOI").orElseThrow().getId();
        Room room = rooms.findByBranchIdAndRoomNumber(branchId, "102").orElseThrow();

        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
        headers.add(HttpHeaders.COOKIE, tokens.getCookieName() + "="
            + tokens.generateToken("housekeeper_hn", "ROLE_HOUSEKEEPER", false));
        String url = "ws://localhost:" + port + "/ws/websocket";
        StompSession session = client.connectAsync(url, headers, new StompSessionHandlerAdapter() { }).get(10, TimeUnit.SECONDS);

        try {
            ArrayBlockingQueue<String> received = new ArrayBlockingQueue<>(4);
            ArrayBlockingQueue<String> bellReceived = new ArrayBlockingQueue<>(4);
            subscribe(session, branchId, received);
            session.subscribe("/user/queue/notifications", new StompFrameHandler() {
                @Override public Type getPayloadType(StompHeaders headers) { return byte[].class; }
                @Override public void handleFrame(StompHeaders headers, Object payload) {
                    bellReceived.offer(new String((byte[]) payload, StandardCharsets.UTF_8));
                }
            });
            boolean subscribed = false;
            for (int attempt = 0; attempt < 100; attempt++) {
                var user = users.getUser("housekeeper_hn");
                long count = user == null ? 0 : user.getSessions().stream()
                    .flatMap(s -> s.getSubscriptions().stream())
                    .filter(sub -> sub.getDestination().equals("/topic/branch/" + branchId + "/rooms")
                        || sub.getDestination().equals("/user/queue/notifications"))
                    .count();
                if (count >= 2) {
                    subscribed = true;
                    break;
                }
                Thread.sleep(50);
            }
            assertThat(subscribed).isTrue();

            Cookie managerCookie = new Cookie(tokens.getCookieName(),
                tokens.generateToken("manager_hn", "ROLE_MANAGER", false));
            mvc.perform(post("/manager/rooms/{id}/dirty", room.getId())
                    .cookie(managerCookie).with(csrf()))
                .andExpect(redirectedUrl("/manager/rooms?tab=rooms"));

            String dirtyMsg = received.poll(10, TimeUnit.SECONDS);
            assertThat(dirtyMsg)
                .contains("\"roomId\":" + room.getId(), "\"cleaningStatus\":\"DIRTY\"");
            String bellMsg = bellReceived.poll(10, TimeUnit.SECONDS);
            assertThat(bellMsg)
                .contains("\"eventType\":\"ROOM_NEEDS_CLEANING\"", "\"roomNumber\":\"102\"", "\"/housekeeping/dashboard\"");

            Cookie housekeeperCookie = new Cookie(tokens.getCookieName(),
                tokens.generateToken("housekeeper_hn", "ROLE_HOUSEKEEPER", false));
            mvc.perform(post("/housekeeping/rooms/{roomId}/clean", room.getId())
                    .cookie(housekeeperCookie).with(csrf()))
                .andExpect(redirectedUrl("/housekeeping/dashboard"));

            String cleanMsg = received.poll(10, TimeUnit.SECONDS);
            assertThat(cleanMsg)
                .contains("\"roomId\":" + room.getId(), "\"cleaningStatus\":\"CLEAN\"");
        } finally {
            session.disconnect();
            client.stop();
        }
    }

    private void subscribe(StompSession session, Long branchId, ArrayBlockingQueue<String> received) {
        session.subscribe("/topic/branch/" + branchId + "/rooms", new StompFrameHandler() {
            @Override public Type getPayloadType(StompHeaders headers) { return byte[].class; }
            @Override public void handleFrame(StompHeaders headers, Object payload) {
                received.offer(new String((byte[]) payload, StandardCharsets.UTF_8));
            }
        });
    }
}
