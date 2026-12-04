package com.hotel.chain.service;

import com.hotel.chain.entity.Room;

/** Publish room and branch notifications after the database transaction commits. */
public interface RoomRealtimeService {
    record RoomStatusMessage(Long roomId, String roomNumber, String newStatus,
                             String cleaningStatus, String guestName) { }

    void roomChanged(Room room, String guestName);

    void roomChanged(Room room, String displayedStatus, String guestName);

    void sendAfterCommit(String destination, Object message);
}
