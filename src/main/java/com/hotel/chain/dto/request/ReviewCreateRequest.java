package com.hotel.chain.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewCreateRequest {

    @NotNull(message = "Vui lòng chọn số sao đánh giá từ 1 đến 5")
    @Min(value = 1, message = "Số sao đánh giá tối thiểu là 1")
    @Max(value = 5, message = "Số sao đánh giá tối đa là 5")
    private Integer ratingStars;

    @NotBlank(message = "Vui lòng nhập nhận xét chi tiết về trải nghiệm lưu trú")
    @Size(max = 2000, message = "Nội dung nhận xét tối đa 2000 ký tự")
    private String commentText;

    private String imageUrls;
}
