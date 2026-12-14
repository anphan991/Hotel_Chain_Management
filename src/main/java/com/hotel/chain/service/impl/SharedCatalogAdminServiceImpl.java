package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.AmenityFormRequest;
import com.hotel.chain.dto.request.ServiceCategoryFormRequest;
import com.hotel.chain.dto.response.AmenityAdminRowDTO;
import com.hotel.chain.dto.response.ServiceCategoryAdminRowDTO;
import com.hotel.chain.entity.Amenity;
import com.hotel.chain.entity.ServiceCategory;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.mapper.SharedCatalogMapper;
import com.hotel.chain.repository.AmenityRepository;
import com.hotel.chain.repository.HotelServiceRepository;
import com.hotel.chain.repository.RoomTypeRepository;
import com.hotel.chain.repository.ServiceCategoryRepository;
import com.hotel.chain.service.SharedCatalogAdminService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class SharedCatalogAdminServiceImpl implements SharedCatalogAdminService {

    private static final String ACTIVE_AMENITIES_CACHE = "activeAmenities";

    private final AmenityRepository amenityRepository;
    private final ServiceCategoryRepository categoryRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final HotelServiceRepository hotelServiceRepository;
    private final SharedCatalogMapper mapper;

    public SharedCatalogAdminServiceImpl(
        AmenityRepository amenityRepository,
        ServiceCategoryRepository categoryRepository,
        RoomTypeRepository roomTypeRepository,
        HotelServiceRepository hotelServiceRepository,
        SharedCatalogMapper mapper
    ) {
        this.amenityRepository = amenityRepository;
        this.categoryRepository = categoryRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.hotelServiceRepository = hotelServiceRepository;
        this.mapper = mapper;
    }

    // ===================== Amenity =====================

    @Override
    public List<AmenityAdminRowDTO> listAmenities(String keyword, Boolean active) {
        Map<Long, Long> usage = toCountMap(roomTypeRepository.countRoomTypesGroupedByAmenityId());
        String kw = normalizeKeyword(keyword);
        return amenityRepository.findAllByOrderByIdAsc().stream()
            .filter(a -> active == null || active == Boolean.TRUE.equals(a.getIsActive()))
            .filter(a -> kw == null
                || contains(a.getAmenityCode(), kw)
                || contains(a.getAmenityName(), kw)
                || contains(a.getDescription(), kw))
            .map(a -> mapper.toAmenityRowDto(a, usage.getOrDefault(a.getId(), 0L)))
            .toList();
    }

    @Override
    public AmenityAdminRowDTO getAmenityRow(Long id) {
        Amenity amenity = findAmenity(id);
        return mapper.toAmenityRowDto(amenity, roomTypeRepository.countByAmenityId(id));
    }

    @Override
    @Transactional
    @CacheEvict(value = ACTIVE_AMENITIES_CACHE, allEntries = true)
    public AmenityAdminRowDTO createAmenity(AmenityFormRequest form) {
        String code = requireValidCode(form);
        if (amenityRepository.existsByAmenityCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("amenityCode", "Mã tiện nghi '" + code + "' đã tồn tại.");
        }
        Amenity saved = amenityRepository.save(mapper.toNewAmenity(form));
        return mapper.toAmenityRowDto(saved, 0);
    }

    @Override
    @Transactional
    @CacheEvict(value = ACTIVE_AMENITIES_CACHE, allEntries = true)
    public AmenityAdminRowDTO updateAmenity(Long id, AmenityFormRequest form) {
        Amenity amenity = findAmenity(id);
        String code = requireValidCode(form);
        if (amenityRepository.existsByAmenityCodeIgnoreCaseAndIdNot(code, id)) {
            throw new DuplicateResourceException("amenityCode", "Mã tiện nghi '" + code + "' đã tồn tại.");
        }
        mapper.updateAmenity(amenity, form);
        Amenity saved = amenityRepository.save(amenity);
        return mapper.toAmenityRowDto(saved, roomTypeRepository.countByAmenityId(id));
    }

    @Override
    @Transactional
    @CacheEvict(value = ACTIVE_AMENITIES_CACHE, allEntries = true)
    public AmenityAdminRowDTO saveAmenity(AmenityFormRequest form) {
        return form.getId() != null
            ? updateAmenity(form.getId(), form)
            : createAmenity(form);
    }

    @Override
    @Transactional
    @CacheEvict(value = ACTIVE_AMENITIES_CACHE, allEntries = true)
    public AmenityAdminRowDTO toggleAmenityActive(Long id) {
        Amenity amenity = findAmenity(id);
        amenity.setIsActive(!Boolean.TRUE.equals(amenity.getIsActive()));
        Amenity saved = amenityRepository.save(amenity);
        return mapper.toAmenityRowDto(saved, roomTypeRepository.countByAmenityId(id));
    }

    @Override
    @Transactional
    @CacheEvict(value = ACTIVE_AMENITIES_CACHE, allEntries = true)
    public void deleteAmenity(Long id) {
        Amenity amenity = findAmenity(id);
        long usage = roomTypeRepository.countByAmenityId(id);
        if (usage > 0) {
            throw new IllegalStateException("Không thể xóa tiện nghi đang được sử dụng bởi " + usage
                + " hạng phòng. Vui lòng chuyển sang trạng thái tạm ẩn.");
        }
        amenityRepository.delete(amenity);
    }

    // ===================== ServiceCategory =====================

    @Override
    public List<ServiceCategoryAdminRowDTO> listCategories(String keyword) {
        Map<Long, Long> counts = toCountMap(hotelServiceRepository.countServicesGroupedByCategoryId());
        String kw = normalizeKeyword(keyword);
        return categoryRepository.findAllByOrderByIdAsc().stream()
            .filter(c -> kw == null || contains(c.getCategoryName(), kw) || contains(c.getDescription(), kw))
            .map(c -> mapper.toCategoryRowDto(c, counts.getOrDefault(c.getId(), 0L)))
            .toList();
    }

    @Override
    public ServiceCategoryAdminRowDTO getCategoryRow(Long id) {
        ServiceCategory category = findCategory(id);
        return mapper.toCategoryRowDto(category, hotelServiceRepository.countByCategoryId(id));
    }

    @Override
    @Transactional
    public ServiceCategoryAdminRowDTO createCategory(ServiceCategoryFormRequest form) {
        String name = requireCategoryName(form);
        if (categoryRepository.existsByCategoryNameIgnoreCase(name)) {
            throw new DuplicateResourceException("categoryName", "Nhóm dịch vụ '" + name + "' đã tồn tại.");
        }
        ServiceCategory saved = categoryRepository.save(mapper.toNewCategory(form));
        return mapper.toCategoryRowDto(saved, 0);
    }

    @Override
    @Transactional
    public ServiceCategoryAdminRowDTO updateCategory(Long id, ServiceCategoryFormRequest form) {
        ServiceCategory category = findCategory(id);
        String name = requireCategoryName(form);
        if (categoryRepository.existsByCategoryNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("categoryName", "Nhóm dịch vụ '" + name + "' đã tồn tại.");
        }
        mapper.updateCategory(category, form);
        ServiceCategory saved = categoryRepository.save(category);
        return mapper.toCategoryRowDto(saved, hotelServiceRepository.countByCategoryId(id));
    }

    @Override
    @Transactional
    public ServiceCategoryAdminRowDTO saveServiceCategory(ServiceCategoryFormRequest form) {
        return form.getId() != null
            ? updateCategory(form.getId(), form)
            : createCategory(form);
    }

    @Override
    @Transactional
    public void deleteCategory(Long id) {
        ServiceCategory category = findCategory(id);
        long count = hotelServiceRepository.countByCategoryId(id);
        if (count > 0) {
            throw new IllegalStateException(
                "Không thể xóa nhóm dịch vụ đang có " + count + " dịch vụ tham chiếu.");
        }
        categoryRepository.delete(category);
    }

    // ===================== helpers =====================

    private Amenity findAmenity(Long id) {
        return amenityRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tiện nghi với ID " + id));
    }

    private ServiceCategory findCategory(Long id) {
        return categoryRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhóm dịch vụ với ID " + id));
    }

    private String requireValidCode(AmenityFormRequest form) {
        String code = mapper.normalizeAmenityCode(form.getAmenityCode());
        if (code.isEmpty() || code.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("Mã tiện nghi không hợp lệ (không được trống hoặc chứa khoảng trắng).");
        }
        return code;
    }

    private String requireCategoryName(ServiceCategoryFormRequest form) {
        String name = form.getCategoryName() == null ? "" : form.getCategoryName().trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Tên nhóm dịch vụ không được để trống.");
        }
        return name;
    }

    private Map<Long, Long> toCountMap(List<Object[]> rows) {
        Map<Long, Long> map = new HashMap<>();
        for (Object[] row : rows) {
            map.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
        }
        return map;
    }

    private String normalizeKeyword(String keyword) {
        return keyword == null || keyword.isBlank() ? null : keyword.trim().toLowerCase(Locale.ROOT);
    }

    private boolean contains(String value, String lowerKeyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(lowerKeyword);
    }
}
