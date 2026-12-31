package com.hotel.chain.service;

import com.hotel.chain.dto.request.RoomFormRequest;
import com.hotel.chain.dto.request.RoomTypeFormRequest;
import com.hotel.chain.entity.Amenity;
import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.RoomImage;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.entity.enums.RoomStatus;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

public interface RoomTypeService {
    List<RoomType> getRoomTypesByBranch(Long branchId);

    RoomType getRoomTypeById(Long id);

    RoomType saveRoomType(Long branchId, RoomTypeFormRequest form);

    default void toggleRoomTypeStatus(Long id) {
        throw new UnsupportedOperationException("Yêu cầu branchId để thay đổi trạng thái hạng phòng.");
    }

    void toggleRoomTypeStatus(Long branchId, Long id);

    List<Room> getRoomsByBranch(Long branchId);

    Room createRoom(Long branchId, RoomFormRequest form);

    default void updateRoomStatus(Long roomId, RoomStatus status) {
        throw new UnsupportedOperationException("Yêu cầu branchId để cập nhật trạng thái phòng.");
    }

    void updateRoomStatus(Long branchId, Long roomId, RoomStatus status);

    List<Amenity> getAllAmenities();

    void uploadRoomTypeImage(Long branchId, Long roomTypeId, MultipartFile file, String caption, boolean isPrimary);

    void setPrimaryRoomTypeImage(Long branchId, Long roomTypeId, Long imageId);

    void deleteRoomTypeImage(Long branchId, Long roomTypeId, Long imageId);

    Map<Long, List<RoomImage>> getRoomImagesByRoomTypeIds(List<Long> roomTypeIds);
}
