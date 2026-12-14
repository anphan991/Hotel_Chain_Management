package com.hotel.chain.repository;

import com.hotel.chain.entity.Amenity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AmenityRepository extends JpaRepository<Amenity, Long> {
    Optional<Amenity> findByAmenityCode(String amenityCode);
    List<Amenity> findByIsActiveTrueOrderByIdAsc();
    List<Amenity> findAllByOrderByIdAsc();
    boolean existsByAmenityCodeIgnoreCase(String amenityCode);
    boolean existsByAmenityCodeIgnoreCaseAndIdNot(String amenityCode, Long id);
}
