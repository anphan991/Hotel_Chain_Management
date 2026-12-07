package com.hotel.chain.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AmenityAdminRowDTO {
    private Long id;
    private String amenityCode;
    private String amenityName;
    private String iconClass;
    private String description;
    private boolean active;
    private long roomTypeUsageCount;

    public boolean getIsActive() {
        return active;
    }
}
