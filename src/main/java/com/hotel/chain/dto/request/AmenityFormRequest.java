package com.hotel.chain.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AmenityFormRequest {

    private Long id;

    @NotBlank(message = "Mã tiện nghi không được để trống")
    @Size(max = 50, message = "Mã tiện nghi tối đa 50 ký tự")
    @Pattern(regexp = "^\\s*[A-Za-z0-9_\\-]+\\s*$",
        message = "Mã tiện nghi chỉ gồm chữ, số, gạch dưới (_) hoặc gạch nối (-), không chứa khoảng trắng")
    private String amenityCode;

    @NotBlank(message = "Tên tiện nghi không được để trống")
    @Size(max = 100, message = "Tên tiện nghi tối đa 100 ký tự")
    private String amenityName;

    @Size(max = 50, message = "Icon class tối đa 50 ký tự")
    @Pattern(regexp = "^$|^\\s*[A-Za-z0-9\\-]+\\s*$",
        message = "Icon class chỉ gồm chữ, số và dấu gạch nối (vd: bi-wifi)")
    private String iconClass;

    @Size(max = 255, message = "Mô tả tối đa 255 ký tự")
    private String description;

    @Builder.Default
    private Boolean isActive = Boolean.TRUE;
}
