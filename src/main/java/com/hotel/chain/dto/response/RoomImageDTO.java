package com.hotel.chain.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomImageDTO {
    private Long id;
    private String imageUrl;
    private String caption;
    private Boolean isPrimary;
    private Integer displayOrder;
}
