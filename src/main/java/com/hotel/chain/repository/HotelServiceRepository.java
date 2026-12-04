package com.hotel.chain.repository;

import com.hotel.chain.entity.HotelService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface HotelServiceRepository extends JpaRepository<HotelService, Long> {
    List<HotelService> findByBranchIdAndIsActiveTrueOrderByServiceNameAsc(Long branchId);
    Optional<HotelService> findByIdAndBranchIdAndIsActiveTrue(Long id, Long branchId);
    Optional<HotelService> findByBranchIdAndServiceCodeIgnoreCase(Long branchId, String serviceCode);

    @Query("""
        SELECT s
        FROM HotelService s
        LEFT JOIN FETCH s.category
        WHERE s.branch.id = :branchId
          AND s.isActive = true
        ORDER BY s.serviceName ASC, s.id ASC
        """)
    List<HotelService> findActiveWithCategoryByBranchId(@Param("branchId") Long branchId);
}
