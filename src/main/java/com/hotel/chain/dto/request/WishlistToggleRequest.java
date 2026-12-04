package com.hotel.chain.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WishlistToggleRequest {

    @NotNull(message = "Vui lòng chọn hạng phòng cần cập nhật danh sách yêu thích")
    private Long roomTypeId;
}
