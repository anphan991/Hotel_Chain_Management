package com.hotel.chain.service.impl;

import com.hotel.chain.entity.Room;
import com.hotel.chain.mapper.FrontOfficeMapper;
import com.hotel.chain.service.RoomRealtimeService;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Broadcast committed room changes to the reception desks of one branch. */
@Service
public class RoomRealtimeServiceImpl implements RoomRealtimeService {
    private static final Logger log = LoggerFactory.getLogger(RoomRealtimeServiceImpl.class);
    private final SimpMessagingTemplate messaging;
    private final FrontOfficeMapper mapper;

    public RoomRealtimeServiceImpl(SimpMessagingTemplate messaging, FrontOfficeMapper mapper) {
        this.messaging = messaging;
        this.mapper = mapper;
    }

    @Override
    public void roomChanged(Room room, String guestName) {
        roomChanged(room, room.getStatus().name(), guestName);
    }

    @Override
    public void roomChanged(Room room, String displayedStatus, String guestName) {
        Long branchId = room.getBranch().getId();
        RoomStatusMessage message = mapper.toRoomStatusMessage(room, displayedStatus, guestName);
        sendAfterCommit("/topic/branch/" + branchId + "/rooms", message);
    }

    @Override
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
