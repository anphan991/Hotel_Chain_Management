package com.hotel.chain.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OnlineServiceSelectionRequest {

    @NotNull(message = "Thiếu mã dịch vụ bổ sung")
    private Long serviceId;

    @NotNull(message = "Vui lòng nhập số lượng dịch vụ")
    @Min(value = 1, message = "Số lượng dịch vụ tối thiểu là 1")
    @Max(value = 99, message = "Số lượng dịch vụ tối đa là 99")
    @Builder.Default
    private Integer quantity = 1;
}
