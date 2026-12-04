package com.hotel.chain.repository;

import com.hotel.chain.entity.BookingDetail;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.repository.projection.BookingStayProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Repository
public interface BookingDetailRepository extends JpaRepository<BookingDetail, Long> {
    List<BookingDetail> findByBookingId(Long bookingId);
    List<BookingDetail> findByRoomId(Long roomId);

    /**
     * Các booking detail có khoảng lưu trú giao với [from, to) của chi nhánh.
     * Dùng để tính số đêm phòng đã bán (occupancy) theo hạng phòng.
     */
    @Query("""
        SELECT b.id AS bookingId,
               b.checkInDate AS checkInDate,
               b.checkOutDate AS checkOutDate,
               r.roomType.id AS roomTypeId,
               r.roomType.typeName AS roomTypeName
        FROM BookingDetail bd
        JOIN bd.booking b
        JOIN bd.room r
        WHERE r.branch.id = :branchId
          AND b.status IN :statuses
          AND (bd.status IS NULL OR bd.status <> 'CANCELLED')
          AND b.checkInDate < :to
          AND b.checkOutDate > :from
        """)
    List<BookingStayProjection> findStaysOverlappingPeriod(
        @Param("branchId") Long branchId,
        @Param("from") LocalDate from,
        @Param("to") LocalDate to,
        @Param("statuses") Collection<BookingStatus> statuses
    );
}
