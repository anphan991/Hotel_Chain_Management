package com.hotel.chain.repository;

import com.hotel.chain.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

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
}
