package com.hotel.chain.mapper;

import com.hotel.chain.dto.response.NewsletterSubscribeResponseDTO;
import com.hotel.chain.entity.NewsletterSubscriber;
import org.springframework.stereotype.Component;

/**
 * Manual mapper cho luồng đăng ký nhận bản tin ưu đãi ({@link NewsletterSubscriber}).
 * Thuần Java + {@code @Builder}, tuyệt đối không inject Repository.
 */
@Component
public class NewsletterMapper {

    public NewsletterSubscriber toEntity(String normalizedEmail) {
        return NewsletterSubscriber.builder()
            .email(normalizedEmail)
            .isActive(true)
            .build();
    }

    public NewsletterSubscribeResponseDTO toDto(String normalizedEmail, boolean alreadySubscribed) {
        return NewsletterSubscribeResponseDTO.builder()
            .email(normalizedEmail)
            .subscribed(true)
            .alreadySubscribed(alreadySubscribed)
            .build();
    }
}
