package com.hotel.chain.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ServiceCategoryAdminRowDTO {
    private Long id;
    private String categoryName;
    private String description;
    private long serviceCount;
}
