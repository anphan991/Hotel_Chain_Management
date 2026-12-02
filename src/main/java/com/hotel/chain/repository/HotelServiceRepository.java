package com.hotel.chain.repository;

import com.hotel.chain.entity.HotelService;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HotelServiceRepository extends JpaRepository<HotelService, Long> {
    List<HotelService> findByBranchIdAndIsActiveTrueOrderByServiceNameAsc(Long branchId);
    Optional<HotelService> findByIdAndBranchIdAndIsActiveTrue(Long id, Long branchId);
}
