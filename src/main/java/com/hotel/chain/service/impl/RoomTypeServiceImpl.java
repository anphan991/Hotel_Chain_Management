package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.RoomFormRequest;
import com.hotel.chain.dto.request.RoomTypeFormRequest;
import com.hotel.chain.entity.*;
import com.hotel.chain.entity.enums.CleaningStatus;
import com.hotel.chain.entity.enums.RoomStatus;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.repository.*;
import com.hotel.chain.dto.response.ImageUploadResultDTO;
import com.hotel.chain.service.RoomTypeService;
import com.hotel.chain.storage.CloudinaryStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashSet;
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

        RoomType roomType;
        if (form.getId() != null) {
            roomType = getRoomTypeById(form.getId());
            // Đảm bảo không sửa loại phòng của chi nhánh khác
            if (!roomType.getBranch().getId().equals(branchId)) {
                throw new IllegalArgumentException("Bạn không có quyền sửa loại phòng của chi nhánh khác!");
            }
        } else {
            roomType = new RoomType();
            roomType.setBranch(branch);
        }

        roomType.setTypeCode(form.getTypeCode().trim().toUpperCase());
        roomType.setTypeName(form.getTypeName().trim());
        roomType.setMaxCapacity(form.getMaxCapacity());
        roomType.setNumBeds(form.getNumBeds());
        roomType.setBasePrice(form.getBasePrice());
        roomType.setAreaM2(form.getAreaM2());
        roomType.setDescription(form.getDescription());
        roomType.setIsActive(form.getIsActive() == null || form.getIsActive());

        // Gán tiện nghi
        if (form.getAmenityIds() != null && !form.getAmenityIds().isEmpty()) {
            List<Amenity> selectedAmenities = amenityRepository.findAllById(form.getAmenityIds());
            roomType.setAmenities(new HashSet<>(selectedAmenities));
        } else {
            roomType.getAmenities().clear();
        }

        return roomTypeRepository.save(roomType);
    }

    @Override
    public void toggleRoomTypeStatus(Long id) {
        RoomType roomType = getRoomTypeById(id);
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

        // Kiểm tra trùng lặp số phòng trong cùng chi nhánh
        if (roomRepository.findByBranchIdAndRoomNumber(branchId, form.getRoomNumber().trim()).isPresent()) {
            throw new DuplicateResourceException("roomNumber", "Số phòng '" + form.getRoomNumber() + "' đã tồn tại tại chi nhánh này!");
        }

        Room room = Room.builder()
            .branch(branch)
            .roomType(roomType)
            .roomNumber(form.getRoomNumber().trim())
            .floorNum(form.getFloorNum())
            .status(RoomStatus.AVAILABLE)
            .cleaningStatus(CleaningStatus.CLEAN)
            .description(form.getDescription())
            .build();

        return roomRepository.save(room);
    }

    @Override
    public void updateRoomStatus(Long roomId, RoomStatus status) {
        Room room = roomRepository.findById(roomId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phòng ID: " + roomId));
        room.setStatus(status);
        roomRepository.save(room);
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

        try {
            ImageUploadResultDTO uploadResult = cloudinaryStorageService.uploadImage(file, "rooms");
            String secureUrl = uploadResult.getSecureUrl();
            List<RoomImage> existing = roomImageRepository.findByRoomTypeIdOrderByDisplayOrderAscIdAsc(roomTypeId);

            if (isPrimary) {
                existing.forEach(img -> img.setIsPrimary(false));
                roomImageRepository.saveAll(existing);
            }

            roomImageRepository.save(RoomImage.builder()
                .roomType(roomType)
                .imageUrl(secureUrl)
                .cloudinaryPublicId(uploadResult.getPublicId())
                .caption(caption != null && !caption.isBlank() ? caption.trim() : roomType.getTypeName())
                .isPrimary(isPrimary || existing.isEmpty())
                .displayOrder(existing.size() + 1)
                .build());
        } catch (IOException e) {
            throw new IllegalStateException("Lỗi tải ảnh lên Cloudinary: " + e.getMessage(), e);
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
