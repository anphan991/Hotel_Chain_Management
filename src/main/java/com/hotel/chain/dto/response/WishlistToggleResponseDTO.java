package com.hotel.chain.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WishlistToggleResponseDTO {
    private Long roomTypeId;
    private boolean inWishlist;
    private long totalCount;
    private String message;
    private WishlistItemDTO item;
}
