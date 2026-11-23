package com.hotel.chain.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PriceListFormRequest {

    private Long id;

    @NotNull(message = "Vui lòng chọn loại phòng áp dụng")
    private Long roomTypeId;

    @NotBlank(message = "Tên đợt giá không được để trống (vd: Giáng Sinh 2026)")
    @Size(max = 100, message = "Tên đợt giá tối đa 100 ký tự")
    private String priceName;

    @NotNull(message = "Ngày bắt đầu không được để trống")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @NotNull(message = "Ngày kết thúc không được để trống")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    @NotNull(message = "Mức giá áp dụng không được để trống")
    @DecimalMin(value = "0.0", inclusive = false, message = "Mức giá phải lớn hơn 0 VNĐ")
    private BigDecimal price;

    @Builder.Default
    private Boolean isActive = true;

    // Kiểm tra logic: Ngày kết thúc không được trước ngày bắt đầu
    @AssertTrue(message = "Ngày kết thúc phải diễn ra sau hoặc cùng ngày với ngày bắt đầu")
    public boolean isValidDateRange() {
        if (startDate == null || endDate == null) {
            return true;
        }
        return !endDate.isBefore(startDate);
    }
}
