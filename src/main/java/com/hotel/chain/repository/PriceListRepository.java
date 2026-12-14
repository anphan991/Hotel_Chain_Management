package com.hotel.chain.repository;

import com.hotel.chain.entity.PriceList;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface PriceListRepository extends JpaRepository<PriceList, Long> {

    List<PriceList> findByRoomTypeIdAndIsActiveTrueOrderByStartDateAsc(Long roomTypeId);

    @Query("""
        SELECT pl
        FROM PriceList pl
        JOIN FETCH pl.roomType rt
        JOIN FETCH pl.branch b
        WHERE b.id = :branchId
        ORDER BY pl.startDate DESC, pl.id DESC
        """)
    List<PriceList> findByBranchIdWithRoomType(@Param("branchId") Long branchId);

    @Query("""
        SELECT pl
        FROM PriceList pl
        WHERE pl.roomType.id = :roomTypeId
          AND pl.isActive = true
          AND pl.startDate <= :targetDate
          AND pl.endDate >= :targetDate
        ORDER BY pl.price DESC, pl.id DESC
        """)
    List<PriceList> findEffectivePricesForDate(
        @Param("roomTypeId") Long roomTypeId,
        @Param("targetDate") LocalDate targetDate
    );

    @Query("""
        SELECT pl
        FROM PriceList pl
        WHERE pl.roomType.id = :roomTypeId
          AND pl.isActive = true
          AND pl.startDate <= :endDate
          AND pl.endDate >= :startDate
        ORDER BY pl.startDate ASC, pl.price DESC
        """)
    List<PriceList> findOverlappingPriceLists(
        @Param("roomTypeId") Long roomTypeId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );
}
