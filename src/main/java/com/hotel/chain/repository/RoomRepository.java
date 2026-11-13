package com.hotel.chain.repository;

import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.enums.CleaningStatus;
import com.hotel.chain.entity.enums.RoomStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {
    List<Room> findByBranchId(Long branchId);
    List<Room> findByBranchIdAndStatus(Long branchId, RoomStatus status);
    List<Room> findByBranchIdAndCleaningStatus(Long branchId, CleaningStatus cleaningStatus);
    Optional<Room> findByBranchIdAndRoomNumber(Long branchId, String roomNumber);
    long countByBranchIdAndStatus(Long branchId, RoomStatus status);
}
