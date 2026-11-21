package com.hotel.chain.repository;

import com.hotel.chain.entity.RoomImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoomImageRepository extends JpaRepository<RoomImage, Long> {
    List<RoomImage> findByRoomTypeIdOrderByDisplayOrderAscIdAsc(Long roomTypeId);
    List<RoomImage> findByRoomTypeIdInOrderByDisplayOrderAscIdAsc(List<Long> roomTypeIds);
}
