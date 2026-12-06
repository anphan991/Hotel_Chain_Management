package com.hotel.chain.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * UC27 - Admin thêm mới hoặc cập nhật tiện nghi phòng dùng chung toàn chuỗi.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AmenityFormRequest {

    private Long id;

    @NotBlank(message = "Mã tiện nghi không được để trống")
    @Size(max = 50, message = "Mã tiện nghi tối đa 50 ký tự")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Mã tiện nghi chỉ gồm chữ cái, số, gạch dưới hoặc gạch ngang")
    private String amenityCode;

    @NotBlank(message = "Tên tiện nghi không được để trống")
    @Size(max = 100, message = "Tên tiện nghi tối đa 100 ký tự")
    private String amenityName;

    @Size(max = 50, message = "Mã icon tối đa 50 ký tự")
    private String iconClass;

    @Size(max = 255, message = "Mô tả tối đa 255 ký tự")
    private String description;

    @Builder.Default
    private Boolean isActive = true;
}
