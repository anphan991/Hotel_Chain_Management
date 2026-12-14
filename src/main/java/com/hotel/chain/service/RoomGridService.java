package com.hotel.chain.service;

import java.util.List;
import java.util.Map;

/** The reception room map and branch cleaning workflow. */
public interface RoomGridService {
    record RoomCard(Long id, String number, Integer floor, String roomType,
                    String status, String cleaningStatus, String label,
                    String guestName, Long bookingId, Long detailId) { }

    record CleaningRoom(Long id, String number, Integer floor, String roomType, String cleaningStatus) { }

    Map<Integer, List<RoomCard>> roomsByFloor(Long branchId);
    List<CleaningRoom> roomsAwaitingCleaning(Long branchId);

    void markClean(Long branchId, Long roomId);
    void markDirty(Long branchId, Long roomId);
}
