package com.hotel.chain.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * UC24 - Admin mở mới hoặc cập nhật thông tin chi nhánh khách sạn.
 * Ảnh đại diện chi nhánh được tải lên qua Cloud Storage (UC30).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BranchFormRequest {

    @NotBlank(message = "Vui lòng nhập mã chi nhánh")
    @Size(max = 30, message = "Mã chi nhánh tối đa 30 ký tự")
    @Pattern(regexp = "^[A-Za-z0-9._-]+$",
        message = "Mã chi nhánh chỉ gồm chữ cái, số, dấu chấm, gạch dưới hoặc gạch ngang")
    private String branchCode;

    @NotBlank(message = "Vui lòng nhập tên chi nhánh")
    @Size(max = 150, message = "Tên chi nhánh tối đa 150 ký tự")
    private String branchName;

    @NotBlank(message = "Vui lòng nhập địa chỉ chi nhánh")
    @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
    private String address;

    @NotBlank(message = "Vui lòng nhập thành phố")
    @Size(max = 100, message = "Thành phố tối đa 100 ký tự")
    private String city;

    @NotBlank(message = "Vui lòng nhập số hotline")
    @Pattern(regexp = "^[0-9+\\s-]{9,20}$", message = "Số hotline không hợp lệ")
    private String phone;

    @Email(message = "Định dạng email không hợp lệ")
    @Size(max = 100, message = "Email tối đa 100 ký tự")
    private String email;

    @NotNull(message = "Vui lòng chọn số sao xếp hạng")
    @Min(value = 1, message = "Số sao xếp hạng tối thiểu là 1")
    @Max(value = 5, message = "Số sao xếp hạng tối đa là 5")
    @Builder.Default
    private Integer starRating = 4;

    @Size(max = 2000, message = "Mô tả tối đa 2000 ký tự")
    private String description;

    /**
     * Đường dẫn ảnh đại diện chi nhánh đã được tải lên Cloud Storage (UC30).
     */
    private String imageUrl;

    @Builder.Default
    private Boolean isActive = true;
}
