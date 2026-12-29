package com.hotel.chain.repository;

import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.CleaningStatus;
import com.hotel.chain.entity.enums.RoomStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {

    List<Room> findByBranchId(Long branchId);

    @Query("""
        SELECT r
        FROM Room r
        JOIN FETCH r.roomType rt
        JOIN FETCH r.branch b
        WHERE b.id = :branchId
        ORDER BY r.floorNum ASC, r.roomNumber ASC
        """)
    List<Room> findByBranchIdWithRoomType(@Param("branchId") Long branchId);

    List<Room> findByBranchIdAndStatus(Long branchId, RoomStatus status);

    List<Room> findByBranchIdAndCleaningStatus(Long branchId, CleaningStatus cleaningStatus);

    Optional<Room> findByBranchIdAndRoomNumber(Long branchId, String roomNumber);

    long countByBranchIdAndStatus(Long branchId, RoomStatus status);

    List<Room> findByRoomTypeId(Long roomTypeId);

    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM Room r
        JOIN FETCH r.branch
        JOIN FETCH r.roomType
        WHERE r.id = :roomId AND r.branch.id = :branchId
        """)
    Optional<Room> findByIdAndBranchIdForUpdate(
        @Param("roomId") Long roomId,
        @Param("branchId") Long branchId
    );

    @Query("""
        SELECT r
        FROM Room r
        WHERE (:branchId IS NULL OR r.branch.id = :branchId)
          AND r.status <> com.hotel.chain.entity.enums.RoomStatus.MAINTENANCE
        """)
    List<Room> findOperationalRoomsByBranch(@Param("branchId") Long branchId);

    @Query("""
        SELECT r
        FROM Room r
        WHERE r.roomType.id = :roomTypeId
          AND r.status <> com.hotel.chain.entity.enums.RoomStatus.MAINTENANCE
        """)
    List<Room> findOperationalRoomsByRoomTypeId(@Param("roomTypeId") Long roomTypeId);

    /**
     * Tìm danh sách ID các phòng vật lý đã có đơn đặt thuộc trạng thái CONFIRMED / CHECKED_IN
     * giao nhau với khoảng ngày [checkIn, checkOut]:
     * NOT (b.checkOutDate <= :checkIn OR b.checkInDate >= :checkOut)
     */
    @Query("""
        SELECT DISTINCT bd.room.id
        FROM BookingDetail bd
        JOIN bd.booking b
        JOIN bd.room r
        WHERE (:branchId IS NULL OR r.branch.id = :branchId)
          AND b.status IN :activeStatuses
          AND (
              b.status <> com.hotel.chain.entity.enums.BookingStatus.PENDING
              OR (
                  b.paymentLocked = true
                  AND b.holdExpiresAt IS NOT NULL
                  AND b.holdExpiresAt > :now
              )
          )
          AND (bd.status IS NULL OR bd.status <> 'CANCELLED')
          AND NOT (b.checkOutDate <= :checkIn OR b.checkInDate >= :checkOut)
        """)
    List<Long> findBookedRoomIdsAt(
        @Param("branchId") Long branchId,
        @Param("checkIn") LocalDate checkIn,
        @Param("checkOut") LocalDate checkOut,
        @Param("activeStatuses") Collection<BookingStatus> activeStatuses,
        @Param("now") LocalDateTime now
    );

    default List<Long> findBookedRoomIds(
        Long branchId,
        LocalDate checkIn,
        LocalDate checkOut,
        Collection<BookingStatus> activeStatuses
    ) {
        return findBookedRoomIdsAt(branchId, checkIn, checkOut, activeStatuses, LocalDateTime.now());
    }

    @Query("""
        SELECT DISTINCT bd.room.id FROM BookingDetail bd JOIN bd.booking b
        WHERE bd.room.branch.id = :branchId AND b.id <> :bookingId
          AND b.status IN :activeStatuses
          AND (b.status <> com.hotel.chain.entity.enums.BookingStatus.PENDING
               OR (b.paymentLocked = true AND b.holdExpiresAt IS NOT NULL AND b.holdExpiresAt > :now))
          AND (bd.status IS NULL OR bd.status <> 'CANCELLED')
          AND NOT (b.checkOutDate <= :checkIn OR b.checkInDate >= :checkOut)
        """)
    List<Long> findBookedRoomIdsExcludingBookingAt(
        @Param("branchId") Long branchId,
        @Param("bookingId") Long bookingId,
        @Param("checkIn") LocalDate checkIn,
        @Param("checkOut") LocalDate checkOut,
        @Param("activeStatuses") Collection<BookingStatus> activeStatuses,
        @Param("now") LocalDateTime now
    );

    default List<Long> findBookedRoomIdsExcludingBooking(
        Long branchId,
        Long bookingId,
        LocalDate checkIn,
        LocalDate checkOut,
        Collection<BookingStatus> activeStatuses
    ) {
        return findBookedRoomIdsExcludingBookingAt(
            branchId, bookingId, checkIn, checkOut, activeStatuses, LocalDateTime.now());
    }

    @Query("""
        SELECT DISTINCT bd.room.id FROM BookingDetail bd JOIN bd.booking b
        WHERE bd.room.branch.id = :branchId AND b.id <> :bookingId
          AND b.status IN :activeStatuses
          AND (b.status <> com.hotel.chain.entity.enums.BookingStatus.PENDING
               OR (b.paymentLocked = true AND b.holdExpiresAt IS NOT NULL AND b.holdExpiresAt > :now))
          AND (bd.status IS NULL OR bd.status <> 'CANCELLED')
          AND b.checkOutDate > :today
        """)
    List<Long> findFutureBookedRoomIdsExcludingBookingAt(
        @Param("branchId") Long branchId,
        @Param("bookingId") Long bookingId,
        @Param("activeStatuses") Collection<BookingStatus> activeStatuses,
        @Param("now") LocalDateTime now,
        @Param("today") LocalDate today
    );

    default List<Long> findFutureBookedRoomIdsExcludingBooking(
        Long branchId,
        Long bookingId,
        Collection<BookingStatus> activeStatuses
    ) {
        return findFutureBookedRoomIdsExcludingBookingAt(
            branchId, bookingId, activeStatuses, LocalDateTime.now(), LocalDate.now());
    }

    @Query("""
        SELECT DISTINCT bd.room.id
        FROM BookingDetail bd
        JOIN bd.booking b
        JOIN bd.room r
        WHERE r.roomType.id = :roomTypeId
          AND b.status IN :activeStatuses
          AND (
              b.status <> com.hotel.chain.entity.enums.BookingStatus.PENDING
              OR (
                  b.paymentLocked = true
                  AND b.holdExpiresAt IS NOT NULL
                  AND b.holdExpiresAt > :now
              )
          )
          AND (bd.status IS NULL OR bd.status <> 'CANCELLED')
          AND NOT (b.checkOutDate <= :checkIn OR b.checkInDate >= :checkOut)
        """)
    List<Long> findBookedRoomIdsByRoomTypeAt(
        @Param("roomTypeId") Long roomTypeId,
        @Param("checkIn") LocalDate checkIn,
        @Param("checkOut") LocalDate checkOut,
        @Param("activeStatuses") Collection<BookingStatus> activeStatuses,
        @Param("now") LocalDateTime now
    );

    default List<Long> findBookedRoomIdsByRoomType(
        Long roomTypeId,
        LocalDate checkIn,
        LocalDate checkOut,
        Collection<BookingStatus> activeStatuses
    ) {
        return findBookedRoomIdsByRoomTypeAt(roomTypeId, checkIn, checkOut, activeStatuses, LocalDateTime.now());
    }
}
