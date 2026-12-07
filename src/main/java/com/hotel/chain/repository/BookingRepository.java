package com.hotel.chain.repository;

import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.enums.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b WHERE b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);
    Optional<Booking> findByBookingCode(String bookingCode);
    Optional<Booking> findByBookingCodeIgnoreCaseAndCustomerPhone(String bookingCode, String phone);
    List<Booking> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Booking> findByBranchIdAndStatus(Long branchId, BookingStatus status);

    long countByBranchIdAndStatus(Long branchId, BookingStatus status);

    long countByStatus(BookingStatus status);

    long countByCreatedAtBetween(LocalDateTime from, LocalDateTime to);

    /**
     * UC23 / ADM01 - Các đơn đặt phòng mới phát sinh gần nhất trên toàn chuỗi,
     * nạp sẵn chi nhánh và khách hàng để render dashboard không phát sinh N+1.
     */
    @Query("""
        SELECT b
        FROM Booking b
        JOIN FETCH b.branch
        LEFT JOIN FETCH b.customer
        ORDER BY b.createdAt DESC, b.id DESC
        """)
    List<Booking> findRecentChainBookings(org.springframework.data.domain.Pageable pageable);

    long countByBranchIdAndCheckInDateAndStatusIn(
        Long branchId,
        LocalDate checkInDate,
        Collection<BookingStatus> statuses
    );

    long countByBranchIdAndCheckOutDateAndStatusIn(
        Long branchId,
        LocalDate checkOutDate,
        Collection<BookingStatus> statuses
    );

    List<Booking> findByBookingCodeIn(Collection<String> bookingCodes);

    List<Booking> findByPayosOrderCode(Long payosOrderCode);

    @Query("""
        SELECT DISTINCT b
        FROM Booking b
        LEFT JOIN FETCH b.branch
        LEFT JOIN FETCH b.customer c
        LEFT JOIN FETCH c.account
        LEFT JOIN FETCH b.bookingDetails bd
        LEFT JOIN FETCH bd.room r
        LEFT JOIN FETCH r.roomType
        WHERE c.id = :customerId
        ORDER BY b.createdAt DESC, b.id DESC
        """)
    List<Booking> findDetailedByCustomerIdOrderByCreatedAtDesc(@Param("customerId") Long customerId);

    @Query("""
        SELECT DISTINCT b
        FROM Booking b
        LEFT JOIN FETCH b.branch
        LEFT JOIN FETCH b.customer c
        LEFT JOIN FETCH c.account
        LEFT JOIN FETCH b.bookingDetails bd
        LEFT JOIN FETCH bd.room r
        LEFT JOIN FETCH r.roomType
        WHERE UPPER(b.bookingCode) = UPPER(:bookingCode)
          AND c.phone = :phone
        """)
    Optional<Booking> findDetailedByBookingCodeIgnoreCaseAndCustomerPhone(
        @Param("bookingCode") String bookingCode,
        @Param("phone") String phone
    );

    @Query("""
        SELECT DISTINCT b
        FROM Booking b
        LEFT JOIN FETCH b.branch
        LEFT JOIN FETCH b.customer c
        LEFT JOIN FETCH c.account
        LEFT JOIN FETCH b.bookingDetails bd
        LEFT JOIN FETCH bd.room r
        LEFT JOIN FETCH r.roomType
        WHERE b.id = :id
        """)
    Optional<Booking> findDetailedById(@Param("id") Long id);

    @Query("""
        SELECT DISTINCT b
        FROM Booking b
        LEFT JOIN FETCH b.branch
        LEFT JOIN FETCH b.customer c
        LEFT JOIN FETCH c.account
        LEFT JOIN FETCH b.bookingDetails bd
        LEFT JOIN FETCH bd.room r
        LEFT JOIN FETCH r.roomType
        WHERE b.bookingCode = :bookingCode
        """)
    Optional<Booking> findDetailedByBookingCode(@Param("bookingCode") String bookingCode);

    @Query("""
        SELECT DISTINCT b
        FROM Booking b
        LEFT JOIN FETCH b.branch
        LEFT JOIN FETCH b.customer c
        LEFT JOIN FETCH c.account
        LEFT JOIN FETCH b.bookingDetails bd
        LEFT JOIN FETCH bd.room r
        LEFT JOIN FETCH r.roomType
        WHERE b.bookingCode IN :bookingCodes
        ORDER BY b.id ASC
        """)
    List<Booking> findDetailedByBookingCodeIn(@Param("bookingCodes") Collection<String> bookingCodes);

    @Query("""
        SELECT b
        FROM Booking b
        WHERE b.status = com.hotel.chain.entity.enums.BookingStatus.PENDING
          AND b.paymentLocked = true
          AND b.holdExpiresAt IS NOT NULL
          AND b.holdExpiresAt <= :now
        """)
    List<Booking> findExpiredPaymentLockedBookings(@Param("now") LocalDateTime now);

    boolean existsByBookingCode(String bookingCode);

    @Query("""
        SELECT b
        FROM Booking b
        JOIN b.customer c
        WHERE b.branch.id = :branchId
          AND (:filterByArrivalDate = false OR b.checkInDate = :arrivalDate)
          AND (:filterByStatus = false OR b.status = :status)
          AND (
              LOWER(b.bookingCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
              OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
              OR c.phone LIKE CONCAT('%', :keyword, '%')
          )
        ORDER BY b.createdAt DESC, b.id DESC
        """)
    Page<Booking> searchReceptionBookings(
        @Param("branchId") Long branchId,
        @Param("filterByArrivalDate") boolean filterByArrivalDate,
        @Param("arrivalDate") LocalDate arrivalDate,
        @Param("filterByStatus") boolean filterByStatus,
        @Param("status") BookingStatus status,
        @Param("keyword") String keyword,
        Pageable pageable
    );
}
