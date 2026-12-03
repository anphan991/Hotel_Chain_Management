package com.hotel.chain.repository;

import com.hotel.chain.entity.ServiceUsage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceUsageRepository extends JpaRepository<ServiceUsage, Long> {
    List<ServiceUsage> findByBookingDetailBookingIdOrderByUsedAtAscIdAsc(Long bookingId);
}
