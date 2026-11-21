package com.hotel.chain.repository;

import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    Optional<Booking> findByBookingCode(String bookingCode);
    Optional<Booking> findByBookingCodeIgnoreCaseAndCustomerPhone(String bookingCode, String phone);
    List<Booking> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Booking> findByBranchIdAndStatus(Long branchId, BookingStatus status);
}
