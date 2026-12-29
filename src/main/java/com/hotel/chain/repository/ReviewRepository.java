package com.hotel.chain.repository;

import com.hotel.chain.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    Optional<Review> findByBookingId(Long bookingId);

    boolean existsByBookingId(Long bookingId);

    List<Review> findByBookingIdIn(Collection<Long> bookingIds);

    @Query("""
        SELECT r
        FROM Review r
        JOIN FETCH r.customer c
        WHERE r.roomType.id = :roomTypeId
          AND r.status = :status
        ORDER BY r.createdAt DESC, r.id DESC
        """)
    List<Review> findAllByRoomTypeIdAndStatusWithCustomer(
        @Param("roomTypeId") Long roomTypeId,
        @Param("status") String status
    );

    @Query("""
        SELECT r
        FROM Review r
        JOIN FETCH r.customer c
        WHERE r.roomType.id IN :roomTypeIds
          AND r.status = :status
        """)
    List<Review> findAllByRoomTypeIdInAndStatus(
        @Param("roomTypeIds") List<Long> roomTypeIds,
        @Param("status") String status
    );

    Page<Review> findByRoomTypeIdAndStatusOrderByCreatedAtDesc(Long roomTypeId, String status, Pageable pageable);

    @Query("""
        SELECT r
        FROM Review r
        JOIN FETCH r.customer c
        JOIN FETCH r.roomType rt
        JOIN FETCH rt.branch b
        LEFT JOIN FETCH r.booking bk
        WHERE (:hasStatus = false OR r.status = :status)
          AND (:branchId IS NULL OR b.id = :branchId)
          AND (:rating IS NULL OR r.ratingStars = :rating)
          AND (:hasKeyword = false
               OR LOWER(c.fullName) LIKE CONCAT('%', :keywordLower, '%')
               OR LOWER(c.email) LIKE CONCAT('%', :keywordLower, '%')
               OR LOWER(r.commentText) LIKE CONCAT('%', :keywordLower, '%'))
        ORDER BY r.createdAt DESC, r.id DESC
        """)
    List<Review> searchForModerationInternal(
        @Param("hasStatus") boolean hasStatus,
        @Param("status") String status,
        @Param("branchId") Long branchId,
        @Param("rating") Integer rating,
        @Param("hasKeyword") boolean hasKeyword,
        @Param("keywordLower") String keywordLower
    );

    default List<Review> searchForModeration(String status, Long branchId, Integer rating, String keyword) {
        String safeStatus = (status != null && !status.isBlank()) ? status.trim() : "";
        String safeKeyword = (keyword != null && !keyword.isBlank())
            ? keyword.trim().toLowerCase(java.util.Locale.ROOT)
            : "";
        return searchForModerationInternal(
            !safeStatus.isEmpty(),
            safeStatus,
            branchId,
            rating,
            !safeKeyword.isEmpty(),
            safeKeyword
        );
    }

    long countByStatus(String status);
}
