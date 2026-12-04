package com.hotel.chain.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WishlistSyncRequest {

    @NotNull(message = "Danh sách hạng phòng đồng bộ không được null")
    @Builder.Default
    private List<Long> roomTypeIds = new ArrayList<>();
}
