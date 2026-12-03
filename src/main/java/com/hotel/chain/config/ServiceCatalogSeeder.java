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
        ServiceCategory foodMinibar = ensureCategory("Ăn uống & Minibar",
            "Nước giải khát, đồ ăn nhẹ trong phòng và ẩm thực tại bàn");
        ServiceCategory laundry = ensureCategory("Giặt ủi", "Giặt hấp, ủi lấy nhanh trong ngày");
        ServiceCategory spa = ensureCategory("Spa & Thư giãn", "Liệu trình massage thảo dược và xông hơi chuẩn 5 sao");
        ServiceCategory transport = ensureCategory("Đưa đón & Di chuyển", "Xe đưa đón sân bay và thuê xe riêng tham quan");

        List<HotelBranch> branches = branchRepository.findAll();
        for (HotelBranch branch : branches) {
            String suffix = branch.getBranchCode().replace("CN-", "");
            seedServiceIfAbsent(branch, foodMinibar, "WATER-" + suffix, "Nước suối khoáng Lavie 500ml", "chai", new BigDecimal("20000"));
            seedServiceIfAbsent(branch, foodMinibar, "COCA-" + suffix, "Coca-Cola Minibar", "lon", new BigDecimal("35000"));
            seedServiceIfAbsent(branch, foodMinibar, "BF-" + suffix, "Buffet sáng quốc tế (thêm khách)", "suất", new BigDecimal("250000"));
            seedServiceIfAbsent(branch, laundry, "LAUNDRY-" + suffix, "Giặt ủi trang phục lấy trong ngày", "bộ", new BigDecimal("80000"));
            seedServiceIfAbsent(branch, spa, "SPA60-" + suffix, "Massage thảo dược toàn thân 60 phút", "lượt", new BigDecimal("550000"));
            seedServiceIfAbsent(branch, transport, "AIRPORT-" + suffix, "Xe riêng đưa đón sân bay", "lượt", new BigDecimal("400000"));
        }
        log.info("Danh mục dịch vụ mẫu đã sẵn sàng cho {} chi nhánh.", branches.size());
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
