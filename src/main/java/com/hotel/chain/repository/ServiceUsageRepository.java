package com.hotel.chain.repository;

import com.hotel.chain.entity.ServiceUsage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ServiceUsageRepository extends JpaRepository<ServiceUsage, Long> {
    List<ServiceUsage> findByBookingDetailBookingIdOrderByUsedAtAscIdAsc(Long bookingId);
    void deleteByBookingDetailId(Long bookingDetailId);

    @Query("""
        SELECT su
        FROM ServiceUsage su
        JOIN FETCH su.service
        JOIN FETCH su.bookingDetail bd
        WHERE bd.booking.id = :bookingId
        ORDER BY su.usedAt ASC, su.id ASC
        """)
    List<ServiceUsage> findDetailedByBookingId(@Param("bookingId") Long bookingId);

    @Query("""
        SELECT su
        FROM ServiceUsage su
        JOIN FETCH su.service
        JOIN FETCH su.bookingDetail bd
        WHERE bd.booking.id IN :bookingIds
        ORDER BY su.usedAt ASC, su.id ASC
        """)
    List<ServiceUsage> findDetailedByBookingIdIn(@Param("bookingIds") Collection<Long> bookingIds);
}
