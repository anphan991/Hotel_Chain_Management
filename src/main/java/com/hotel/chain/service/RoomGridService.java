package com.hotel.chain.service;

import java.util.List;
import java.util.Map;

/** The reception room map and its cleaning action. */
public interface RoomGridService {
    record RoomCard(Long id, String number, Integer floor, String roomType,
                    String status, String cleaningStatus, String label,
                    String guestName, Long bookingId, Long detailId) { }

    Map<Integer, List<RoomCard>> roomsByFloor(Long branchId);

    void markClean(Long branchId, Long roomId);
}
