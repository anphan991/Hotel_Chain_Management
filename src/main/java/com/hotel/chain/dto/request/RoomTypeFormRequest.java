package com.hotel.chain.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomTypeFormRequest {
    private Long id;

    @NotBlank(message = "Mã loại phòng không được để trống")
    @Size(max = 50, message = "Mã loại phòng tối đa 50 ký tự")
    private String typeCode;

    @NotBlank(message = "Tên loại phòng không được để trống")
    @Size(max = 100, message = "Tên loại phòng tối đa 100 ký tự")
    private String typeName;

    @NotNull(message = "Sức chứa tối đa không được để trống")
    @Min(value = 1, message = "Sức chứa tối thiểu 1 người")
    @Max(value = 10, message = "Sức chứa tối đa 10 người")
    private Integer maxCapacity;

    @NotNull(message = "Số giường không được để trống")
    @Min(value = 1, message = "Số giường tối thiểu là 1")
    private Integer numBeds;

    @NotNull(message = "Giá cơ bản không được để trống")
    @DecimalMin(value = "0.0", inclusive = false, message = "Giá phòng phải lớn hơn 0")
    private BigDecimal basePrice;

    @Min(value = 10, message = "Diện tích phòng tối thiểu 10m²")
    private Integer areaM2;

    private String description;

    @Builder.Default
    private Boolean isActive = true;

    // Danh sách ID tiện nghi được tick chọn từ checkbox
    @Builder.Default
    private List<Long> amenityIds = new ArrayList<>();
}
