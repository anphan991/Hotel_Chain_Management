package com.hotel.chain.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HotelServiceFormRequest {

    private Long id;

    @NotNull(message = "Vui lòng chọn nhóm danh mục dịch vụ")
    private Long categoryId;

    @NotBlank(message = "Mã dịch vụ không được để trống")
    @Size(max = 30, message = "Mã dịch vụ tối đa 30 ký tự")
    private String serviceCode;

    @NotBlank(message = "Tên dịch vụ không được để trống")
    @Size(max = 150, message = "Tên dịch vụ tối đa 150 ký tự")
    private String serviceName;

    @NotBlank(message = "Đơn vị tính không được để trống (vd: lon, chai, bộ, lượt)")
    @Size(max = 30, message = "Đơn vị tính tối đa 30 ký tự")
    private String unit;

    @NotNull(message = "Đơn giá không được để trống")
    @DecimalMin(value = "0.0", inclusive = true, message = "Đơn giá không được là số âm")
    private BigDecimal unitPrice;

    @Builder.Default
    private Boolean isActive = true;
}
