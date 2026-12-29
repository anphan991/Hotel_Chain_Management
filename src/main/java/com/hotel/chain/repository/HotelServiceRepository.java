package com.hotel.chain.repository;

import com.hotel.chain.entity.HotelService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface HotelServiceRepository extends JpaRepository<HotelService, Long> {

    // Giữ nguyên các phương thức đang được FrontOfficeService (Bạn C) sử dụng
    List<HotelService> findByBranchIdAndIsActiveTrueOrderByServiceNameAsc(Long branchId);

    Optional<HotelService> findByIdAndBranchIdAndIsActiveTrue(Long id, Long branchId);

    @Query("""
        SELECT hs
        FROM HotelService hs
        JOIN FETCH hs.category c
        JOIN FETCH hs.branch b
        WHERE b.id = :branchId
          AND (:categoryId IS NULL OR c.id = :categoryId)
          AND (:hasKeyword = false
               OR LOWER(hs.serviceName) LIKE CONCAT('%', :keywordLower, '%')
               OR LOWER(hs.serviceCode) LIKE CONCAT('%', :keywordLower, '%'))
        ORDER BY c.id ASC, hs.id ASC
        """)
    List<HotelService> findByBranchWithFilterInternal(
        @Param("branchId") Long branchId,
        @Param("categoryId") Long categoryId,
        @Param("hasKeyword") boolean hasKeyword,
        @Param("keywordLower") String keywordLower
    );

    default List<HotelService> findByBranchWithFilter(Long branchId, Long categoryId, String keyword) {
        String safeKeyword = (keyword != null && !keyword.isBlank())
            ? keyword.trim().toLowerCase(java.util.Locale.ROOT)
            : "";
        return findByBranchWithFilterInternal(branchId, categoryId, !safeKeyword.isEmpty(), safeKeyword);
    }

    @Query("""
        SELECT hs
        FROM HotelService hs
        JOIN FETCH hs.category c
        JOIN FETCH hs.branch b
        WHERE b.id = :branchId
          AND hs.isActive = true
        ORDER BY c.id ASC, hs.serviceName ASC
        """)
    List<HotelService> findActiveByBranchIdWithCategory(@Param("branchId") Long branchId);

    /**
     * Alias tương thích với nơi gọi cũ dùng tên findActiveWithCategoryByBranchId.
     */
    default List<HotelService> findActiveWithCategoryByBranchId(Long branchId) {
        return findActiveByBranchIdWithCategory(branchId);
    }

    /**
     * Tìm dịch vụ theo chi nhánh và mã dịch vụ (không phân biệt hoa/thường).
     */
    Optional<HotelService> findByBranchIdAndServiceCodeIgnoreCase(Long branchId, String serviceCode);

    @Query("""
        SELECT hs
        FROM HotelService hs
        JOIN FETCH hs.category c
        JOIN FETCH hs.branch b
        WHERE hs.id = :id
        """)
    Optional<HotelService> findByIdWithCategoryAndBranch(@Param("id") Long id);

    long countByCategoryId(Long categoryId);

    boolean existsByCategoryId(Long categoryId);

    @Query("SELECT hs.category.id, COUNT(hs.id) FROM HotelService hs GROUP BY hs.category.id")
    List<Object[]> countServicesGroupedByCategoryId();

    boolean existsByBranchIdAndServiceCodeIgnoreCase(Long branchId, String serviceCode);

    boolean existsByBranchIdAndServiceCodeIgnoreCaseAndIdNot(Long branchId, String serviceCode, Long id);
}
