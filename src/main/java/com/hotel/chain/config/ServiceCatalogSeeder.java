package com.hotel.chain.config;

import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.HotelService;
import com.hotel.chain.entity.ServiceCategory;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.repository.HotelServiceRepository;
import com.hotel.chain.repository.ServiceCategoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Seed danh mục dịch vụ mẫu. Chạy ở ApplicationReadyEvent để đảm bảo
 * DatabaseSeeder (CommandLineRunner) đã tạo xong chi nhánh. Idempotent.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class ServiceCatalogSeeder {

    private final ServiceCategoryRepository categoryRepository;
    private final HotelServiceRepository hotelServiceRepository;
    private final HotelBranchRepository branchRepository;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seed() {
        ServiceCategory laundry = ensureCategory("Giặt ủi", "Giặt hấp, ủi lấy nhanh trong ngày");
        ServiceCategory spa = ensureCategory("Spa và Thư giãn", "Liệu trình massage thảo dược và xông hơi chuẩn 5 sao");
        ServiceCategory stayAmenities = ensureCategory("Tiện ích lưu trú", "Giường phụ, trang trí phòng kỷ niệm và đặc quyền lưu trú");

        List<HotelBranch> branches = branchRepository.findAll();
        for (HotelBranch branch : branches) {
            String suffix = branch.getBranchCode().replace("CN-", "");
            seedServiceIfAbsent(branch, laundry, "LAUNDRY-" + suffix, "Giặt ủi trang phục lấy trong ngày", "bộ", new BigDecimal("80000"));
            seedServiceIfAbsent(branch, spa, "SPA60-" + suffix, "Massage thảo dược toàn thân 60 phút", "buổi", new BigDecimal("550000"));
            seedServiceIfAbsent(branch, stayAmenities, "EXTRABED-" + suffix, "Bố trí giường phụ (Extra Bed)", "đêm", new BigDecimal("350000"));
            seedServiceIfAbsent(branch, stayAmenities, "DECOR-" + suffix, "Trang trí phòng kỷ niệm và Hoa tươi", "gói", new BigDecimal("400000"));
            seedServiceIfAbsent(branch, stayAmenities, "LATECO-" + suffix, "Gia hạn trả phòng muộn đến 16:00", "gói", new BigDecimal("300000"));
        }
        log.info("Danh mục dịch vụ khách sạn chuẩn đã sẵn sàng cho {} chi nhánh.", branches.size());
    }

    private ServiceCategory ensureCategory(String name, String description) {
        return categoryRepository.findByCategoryNameIgnoreCase(name)
            .orElseGet(() -> categoryRepository.save(ServiceCategory.builder()
                .categoryName(name)
                .description(description)
                .build()));
    }

    private void seedServiceIfAbsent(HotelBranch branch, ServiceCategory category,
                                     String code, String name, String unit, BigDecimal price) {
        if (!hotelServiceRepository.existsByBranchIdAndServiceCodeIgnoreCase(branch.getId(), code)) {
            hotelServiceRepository.save(HotelService.builder()
                .branch(branch)
                .category(category)
                .serviceCode(code)
                .serviceName(name)
                .unit(unit)
                .unitPrice(price)
                .isActive(true)
                .build());
        }
    }
}
