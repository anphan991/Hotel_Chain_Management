package com.hotel.chain.repository;

import com.hotel.chain.entity.HotelBranch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HotelBranchRepository extends JpaRepository<HotelBranch, Long> {
    Optional<HotelBranch> findByBranchCode(String branchCode);
    boolean existsByBranchCodeIgnoreCase(String branchCode);
    Optional<HotelBranch> findByIdAndIsActiveTrue(Long id);
    List<HotelBranch> findByIsActiveTrue();
    List<HotelBranch> findByIsActiveTrueOrderByStarRatingDescIdAsc();
    List<HotelBranch> findByCityIgnoreCaseAndIsActiveTrue(String city);
}
