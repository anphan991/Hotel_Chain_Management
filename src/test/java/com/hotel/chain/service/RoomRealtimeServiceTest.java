package com.hotel.chain.service;

import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.enums.CleaningStatus;
import com.hotel.chain.entity.enums.RoomStatus;
import com.hotel.chain.service.impl.RoomRealtimeServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class RoomRealtimeServiceTest {
    @Test
    void broadcastsOnlyAfterTransactionCommits() {
        SimpMessagingTemplate messaging = mock(SimpMessagingTemplate.class);
        HotelBranch branch = new HotelBranch();
        branch.setId(7L);
        Room room = Room.builder().branch(branch).roomNumber("201")
            .status(RoomStatus.OCCUPIED).cleaningStatus(CleaningStatus.CLEAN).build();
        room.setId(12L);

        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            new RoomRealtimeServiceImpl(messaging).roomChanged(room, "Khách A");
            verifyNoInteractions(messaging);
            TransactionSynchronizationManager.getSynchronizations()
                .forEach(TransactionSynchronization::afterCommit);
            verify(messaging).convertAndSend(eq("/topic/branch/7/rooms"),
                eq(new RoomRealtimeService.RoomStatusMessage(12L, "201", "OCCUPIED", "CLEAN", "Khách A")));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
            TransactionSynchronizationManager.setActualTransactionActive(false);
        }
    }
}
