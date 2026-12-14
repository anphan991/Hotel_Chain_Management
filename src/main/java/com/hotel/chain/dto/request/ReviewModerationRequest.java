package com.hotel.chain.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

/**
 * UC28 - Admin cập nhật trạng thái hiển thị của một đánh giá.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewModerationRequest {

    @NotBlank(message = "Vui lòng chọn trạng thái kiểm duyệt")
    private String status;
}
