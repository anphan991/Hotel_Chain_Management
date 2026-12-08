package com.hotel.chain.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Kết quả đăng ký nhận bản tin ưu đãi (PUB06).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NewsletterSubscribeResponseDTO {
    private String email;
    private boolean subscribed;
    private boolean alreadySubscribed;
}
