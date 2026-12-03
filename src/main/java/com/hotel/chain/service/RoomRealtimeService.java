package com.hotel.chain.service;

import com.hotel.chain.entity.Room;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Broadcast committed room changes to the reception desks of one branch. */
@Service
public class RoomRealtimeService {
    private static final Logger log = LoggerFactory.getLogger(RoomRealtimeService.class);
    private final SimpMessagingTemplate messaging;

    public RoomRealtimeService(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    public record RoomStatusMessage(Long roomId, String roomNumber, String newStatus,
                                    String cleaningStatus, String guestName) { }

    public void roomChanged(Room room, String guestName) {
        roomChanged(room, room.getStatus().name(), guestName);
    }

    public void roomChanged(Room room, String displayedStatus, String guestName) {
        Long branchId = room.getBranch().getId();
        RoomStatusMessage message = new RoomStatusMessage(room.getId(), room.getRoomNumber(),
            displayedStatus, room.getCleaningStatus().name(), guestName);
        sendAfterCommit("/topic/branch/" + branchId + "/rooms", message);
    }

    public void sendAfterCommit(String destination, Object message) {
        Runnable send = () -> {
            try {
                messaging.convertAndSend(destination, message);
            } catch (RuntimeException ex) {
                log.warn("Không thể gửi cập nhật WebSocket tới {}: {}", destination, ex.getMessage());
            }
        };
        if (TransactionSynchronizationManager.isActualTransactionActive()
            && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { send.run(); }
            });
        } else {
            send.run();
        }
    }
}
