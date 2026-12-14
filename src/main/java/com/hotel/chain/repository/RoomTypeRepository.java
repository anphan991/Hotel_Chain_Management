package com.hotel.chain.repository;

import com.hotel.chain.entity.RoomType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoomTypeRepository extends JpaRepository<RoomType, Long> {

    List<RoomType> findByBranchId(Long branchId);

    @Query("SELECT COUNT(DISTINCT rt.id) FROM RoomType rt JOIN rt.amenities a WHERE a.id = :amenityId")
    long countByAmenityId(@Param("amenityId") Long amenityId);

    @Query("SELECT a.id, COUNT(DISTINCT rt.id) FROM RoomType rt JOIN rt.amenities a GROUP BY a.id")
    List<Object[]> countRoomTypesGroupedByAmenityId();

    @Query("""
        SELECT DISTINCT rt
        FROM RoomType rt
        JOIN FETCH rt.branch b
        LEFT JOIN FETCH rt.amenities a
        WHERE b.id = :branchId
        ORDER BY rt.id ASC
        """)
    List<RoomType> findByBranchIdWithAmenities(@Param("branchId") Long branchId);

    List<RoomType> findByBranchIdAndIsActiveTrue(Long branchId);

    List<RoomType> findByIsActiveTrue();

    Optional<RoomType> findByIdAndIsActiveTrue(Long id);

    @Query("""
        SELECT DISTINCT rt
        FROM RoomType rt
        JOIN FETCH rt.branch b
        LEFT JOIN FETCH rt.amenities a
        WHERE rt.isActive = true
          AND b.isActive = true
          AND (:branchId IS NULL OR b.id = :branchId)
        ORDER BY rt.basePrice ASC, rt.id ASC
        """)
    List<RoomType> findActiveWithBranchAndAmenities(@Param("branchId") Long branchId);

    @Query("""
        SELECT DISTINCT rt
        FROM RoomType rt
        JOIN FETCH rt.branch b
        LEFT JOIN FETCH rt.amenities a
        WHERE rt.id = :id
          AND rt.isActive = true
          AND b.isActive = true
        """)
    Optional<RoomType> findActiveByIdWithBranchAndAmenities(@Param("id") Long id);
}
