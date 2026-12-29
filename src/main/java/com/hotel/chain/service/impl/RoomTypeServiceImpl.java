package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.RoomFormRequest;
import com.hotel.chain.dto.request.RoomTypeFormRequest;
import com.hotel.chain.entity.*;
import com.hotel.chain.entity.enums.RoomStatus;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.mapper.RoomTypeMapper;
import com.hotel.chain.repository.*;
import com.hotel.chain.dto.response.ImageUploadResultDTO;
import com.hotel.chain.service.RoomTypeService;
import com.hotel.chain.storage.CloudinaryStorageService;
import com.hotel.chain.service.RoomRealtimeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class RoomTypeServiceImpl implements RoomTypeService {

    private final RoomTypeRepository roomTypeRepository;
    private final RoomRepository roomRepository;
    private final HotelBranchRepository branchRepository;
    private final AmenityRepository amenityRepository;
    private final RoomImageRepository roomImageRepository;
    private final CloudinaryStorageService cloudinaryStorageService;

    private static final List<String> ALLOWED_IMAGE_TYPES = List.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_IMAGE_SIZE_BYTES = 5L * 1024 * 1024;
    private final RoomRealtimeService realtime;
    private final RoomTypeMapper roomTypeMapper;

    @Override
    @Transactional(readOnly = true)
    public List<RoomType> getRoomTypesByBranch(Long branchId) {
        return roomTypeRepository.findByBranchIdWithAmenities(branchId);
    }

    @Override
    @Transactional(readOnly = true)
    public RoomType getRoomTypeById(Long id) {
        return roomTypeRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy loại phòng ID: " + id));
    }

    @Override
    public RoomType saveRoomType(Long branchId, RoomTypeFormRequest form) {
        HotelBranch branch = branchRepository.findById(branchId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chi nhánh ID: " + branchId));

        List<Amenity> selectedAmenities = (form.getAmenityIds() != null && !form.getAmenityIds().isEmpty())
            ? amenityRepository.findAllById(form.getAmenityIds())
            : Collections.emptyList();

        RoomType roomType;
        if (form.getId() != null) {
            roomType = getRoomTypeById(form.getId());
            // Đảm bảo không sửa loại phòng của chi nhánh khác
            if (!roomType.getBranch().getId().equals(branchId)) {
                throw new AccessDeniedException("Bạn không có quyền sửa loại phòng của chi nhánh khác.");
            }
            roomTypeMapper.updateRoomType(roomType, form, selectedAmenities);
        } else {
            roomType = roomTypeMapper.toNewRoomType(branch, form, selectedAmenities);
        }

        return roomTypeRepository.save(roomType);
    }

    @Override
    public void toggleRoomTypeStatus(Long branchId, Long id) {
        RoomType roomType = getRoomTypeById(id);
        if (roomType.getBranch() == null || !roomType.getBranch().getId().equals(branchId)) {
            throw new AccessDeniedException("Bạn không có quyền thay đổi loại phòng của chi nhánh khác.");
        }
        roomType.setIsActive(!Boolean.TRUE.equals(roomType.getIsActive()));
        roomTypeRepository.save(roomType);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Room> getRoomsByBranch(Long branchId) {
        return roomRepository.findByBranchIdWithRoomType(branchId);
    }

    @Override
    public Room createRoom(Long branchId, RoomFormRequest form) {
        HotelBranch branch = branchRepository.findById(branchId)
            .orElseThrow(() -> new ResourceNotFoundException("Chi nhánh không tồn tại"));

        RoomType roomType = getRoomTypeById(form.getRoomTypeId());
        if (roomType.getBranch() == null || !roomType.getBranch().getId().equals(branchId)) {
            throw new AccessDeniedException("Không có quyền thêm phòng cho loại phòng thuộc chi nhánh khác.");
        }

        // Kiểm tra trùng lặp số phòng trong cùng chi nhánh
        if (roomRepository.findByBranchIdAndRoomNumber(branchId, form.getRoomNumber().trim()).isPresent()) {
            throw new DuplicateResourceException("roomNumber", "Số phòng '" + form.getRoomNumber() + "' đã tồn tại tại chi nhánh này!");
        }

        Room room = roomTypeMapper.toNewRoom(branch, roomType, form);
        return roomRepository.save(room);
    }

    @Override
    public void updateRoomStatus(Long branchId, Long roomId, RoomStatus status) {
        Room room = roomRepository.findById(roomId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phòng ID: " + roomId));
        if (room.getBranch() == null || !room.getBranch().getId().equals(branchId)) {
            throw new AccessDeniedException("Bạn không có quyền cập nhật trạng thái phòng của chi nhánh khác.");
        }
        if (room.getStatus() == RoomStatus.OCCUPIED || room.getStatus() == RoomStatus.RESERVED) {
            throw new IllegalStateException("Không thể thay đổi trạng thái thủ công khi phòng đang có khách hoặc đang được giữ chỗ.");
        }
        room.setStatus(status);
        roomRepository.save(room);
        realtime.roomChanged(room, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Amenity> getAllAmenities() {
        return amenityRepository.findByIsActiveTrueOrderByIdAsc();
    }

    @Override
    public void uploadRoomTypeImage(Long branchId, Long roomTypeId, MultipartFile file, String caption, boolean isPrimary) {
        RoomType roomType = roomTypeRepository.findById(roomTypeId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy loại phòng ID: " + roomTypeId));
        if (!roomType.getBranch().getId().equals(branchId)) {
            throw new IllegalArgumentException("Không có quyền cập nhật ảnh cho chi nhánh khác!");
        }
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng chọn file ảnh để tải lên!");
        }
        if (file.getSize() > MAX_IMAGE_SIZE_BYTES) {
            throw new IllegalArgumentException("Kích thước ảnh không được vượt quá 5MB!");
        }
        if (file.getContentType() == null || !ALLOWED_IMAGE_TYPES.contains(file.getContentType().toLowerCase())) {
            throw new IllegalArgumentException("Chỉ chấp nhận định dạng ảnh JPG, PNG hoặc WEBP!");
        }

        ImageUploadResultDTO uploadResult = cloudinaryStorageService.uploadImage(file, "rooms");
        List<RoomImage> existing = roomImageRepository.findByRoomTypeIdOrderByDisplayOrderAscIdAsc(roomTypeId);

        if (isPrimary) {
            existing.forEach(img -> img.setIsPrimary(false));
            roomImageRepository.saveAll(existing);
        }

        roomImageRepository.save(roomTypeMapper.toNewRoomImage(
            roomType,
            uploadResult,
            caption,
            isPrimary || existing.isEmpty(),
            existing.size() + 1
        ));
    }

    @Override
    public void setPrimaryRoomTypeImage(Long branchId, Long roomTypeId, Long imageId) {
        RoomType roomType = getRoomTypeById(roomTypeId);
        if (roomType.getBranch() == null || !roomType.getBranch().getId().equals(branchId)) {
            throw new AccessDeniedException("Không có quyền chỉnh sửa ảnh của chi nhánh khác.");
        }
        List<RoomImage> images = roomImageRepository.findByRoomTypeIdOrderByDisplayOrderAscIdAsc(roomTypeId);
        RoomImage target = images.stream()
            .filter(img -> img.getId().equals(imageId))
            .findFirst()
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy ảnh cần đặt làm đại diện."));
        for (RoomImage img : images) {
            img.setIsPrimary(img.getId().equals(target.getId()));
        }
        roomImageRepository.saveAll(images);
    }

    @Override
    public void deleteRoomTypeImage(Long branchId, Long roomTypeId, Long imageId) {
        RoomType roomType = getRoomTypeById(roomTypeId);
        if (roomType.getBranch() == null || !roomType.getBranch().getId().equals(branchId)) {
            throw new AccessDeniedException("Không có quyền xóa ảnh của chi nhánh khác.");
        }
        RoomImage target = roomImageRepository.findById(imageId)
            .filter(img -> img.getRoomType() != null && img.getRoomType().getId().equals(roomTypeId))
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy ảnh cần xóa."));
        boolean wasPrimary = Boolean.TRUE.equals(target.getIsPrimary());
        String publicId = target.getCloudinaryPublicId();

        roomImageRepository.delete(target);

        if (wasPrimary) {
            List<RoomImage> remaining = roomImageRepository.findByRoomTypeIdOrderByDisplayOrderAscIdAsc(roomTypeId);
            if (!remaining.isEmpty()) {
                RoomImage nextPrimary = remaining.get(0);
                nextPrimary.setIsPrimary(true);
                roomImageRepository.save(nextPrimary);
            }
        }
        if (StringUtils.hasText(publicId)) {
            cloudinaryStorageService.deleteImage(publicId);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, List<RoomImage>> getRoomImagesByRoomTypeIds(List<Long> roomTypeIds) {
        Map<Long, List<RoomImage>> result = new LinkedHashMap<>();
        if (roomTypeIds == null || roomTypeIds.isEmpty()) {
            return result;
        }
        for (RoomImage img : roomImageRepository.findByRoomTypeIdInOrderByDisplayOrderAscIdAsc(roomTypeIds)) {
            result.computeIfAbsent(img.getRoomType().getId(), k -> new java.util.ArrayList<>()).add(img);
        }
        return result;
    }
}
