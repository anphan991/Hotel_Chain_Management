package com.hotel.chain.repository;

import com.hotel.chain.entity.RoomType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoomTypeRepository extends JpaRepository<RoomType, Long> {
    List<RoomType> findByBranchId(Long branchId);
    List<RoomType> findByBranchIdAndIsActiveTrue(Long branchId);
}
