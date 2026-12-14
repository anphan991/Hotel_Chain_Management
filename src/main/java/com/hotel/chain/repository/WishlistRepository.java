package com.hotel.chain.repository;

import com.hotel.chain.entity.Wishlist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WishlistRepository extends JpaRepository<Wishlist, Long> {
    List<Wishlist> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    Optional<Wishlist> findByCustomerIdAndRoomTypeId(Long customerId, Long roomTypeId);
    boolean existsByCustomerIdAndRoomTypeId(Long customerId, Long roomTypeId);
    void deleteByCustomerIdAndRoomTypeId(Long customerId, Long roomTypeId);

    @Query("SELECT w.roomType.id FROM Wishlist w WHERE w.customer.id = :customerId")
    List<Long> findRoomTypeIdsByCustomerId(@Param("customerId") Long customerId);

    @Query("""
        SELECT w
        FROM Wishlist w
        JOIN FETCH w.roomType rt
        JOIN FETCH rt.branch b
        WHERE w.customer.id = :customerId
          AND rt.isActive = true
          AND b.isActive = true
        ORDER BY w.createdAt DESC, w.id DESC
        """)
    List<Wishlist> findDetailedByCustomerIdOrderByCreatedAtDesc(@Param("customerId") Long customerId);
}
