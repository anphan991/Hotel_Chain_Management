package com.hotel.chain.service;

import com.hotel.chain.dto.request.RoomFormRequest;
import com.hotel.chain.dto.request.RoomTypeFormRequest;
import com.hotel.chain.entity.Amenity;
import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.entity.enums.RoomStatus;

import java.util.List;

public interface RoomTypeService {
    List<RoomType> getRoomTypesByBranch(Long branchId);

    RoomType getRoomTypeById(Long id);

    RoomType saveRoomType(Long branchId, RoomTypeFormRequest form);

    void toggleRoomTypeStatus(Long id);

    List<Room> getRoomsByBranch(Long branchId);

    Room createRoom(Long branchId, RoomFormRequest form);

    void updateRoomStatus(Long roomId, RoomStatus status);

    List<Amenity> getAllAmenities();
}
