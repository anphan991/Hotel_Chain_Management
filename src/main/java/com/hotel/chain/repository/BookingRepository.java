package com.hotel.chain.repository;

import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.enums.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    Optional<Booking> findByBookingCode(String bookingCode);
    Optional<Booking> findByBookingCodeIgnoreCaseAndCustomerPhone(String bookingCode, String phone);
    List<Booking> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Booking> findByBranchIdAndStatus(Long branchId, BookingStatus status);

    long countByBranchIdAndStatus(Long branchId, BookingStatus status);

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
