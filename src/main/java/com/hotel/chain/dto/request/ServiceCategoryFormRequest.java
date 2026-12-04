package com.hotel.chain.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ServiceCategoryFormRequest {

    private Long id;

    @NotBlank(message = "Tên nhóm dịch vụ không được để trống")
    @Size(max = 100, message = "Tên nhóm dịch vụ tối đa 100 ký tự")
    private String categoryName;

    @Size(max = 255, message = "Mô tả tối đa 255 ký tự")
    private String description;
}
