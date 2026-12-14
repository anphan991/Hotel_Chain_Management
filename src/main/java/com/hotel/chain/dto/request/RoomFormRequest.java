package com.hotel.chain.dto.request;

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
public class RoomFormRequest {

    private Long id;

    @NotBlank(message = "Số phòng không được để trống (vd: 101, P202)")
    @Size(max = 20, message = "Số phòng tối đa 20 ký tự")
    private String roomNumber;

    @NotNull(message = "Vui lòng chọn loại phòng trực thuộc")
    private Long roomTypeId;

    @NotNull(message = "Tầng không được để trống")
    @Min(value = 1, message = "Tầng tối thiểu là tầng 1")
    private Integer floorNum;

    private String description;
}


