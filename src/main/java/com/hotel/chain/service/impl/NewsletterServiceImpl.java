package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.NewsletterSubscribeRequest;
import com.hotel.chain.dto.response.NewsletterSubscribeResponseDTO;
import com.hotel.chain.entity.NewsletterSubscriber;
import com.hotel.chain.mapper.NewsletterMapper;
import com.hotel.chain.repository.NewsletterSubscriberRepository;
import com.hotel.chain.service.NewsletterService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

@Service
public class NewsletterServiceImpl implements NewsletterService {

    private final NewsletterSubscriberRepository newsletterSubscriberRepository;
    private final NewsletterMapper newsletterMapper;

    public NewsletterServiceImpl(
        NewsletterSubscriberRepository newsletterSubscriberRepository,
        NewsletterMapper newsletterMapper
    ) {
        this.newsletterSubscriberRepository = newsletterSubscriberRepository;
        this.newsletterMapper = newsletterMapper;
    }

    @Override
    @Transactional
    public NewsletterSubscribeResponseDTO subscribe(NewsletterSubscribeRequest request) {
        if (request == null || request.getEmail() == null) {
            throw new IllegalArgumentException("Email không hợp lệ");
        }
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        Optional<NewsletterSubscriber> existingOpt = newsletterSubscriberRepository.findByEmailIgnoreCase(normalizedEmail);

        boolean alreadySubscribed = false;
        if (existingOpt.isPresent()) {
            NewsletterSubscriber existing = existingOpt.get();
            if (Boolean.TRUE.equals(existing.getIsActive())) {
                alreadySubscribed = true;
            } else {
                existing.setIsActive(true);
                newsletterSubscriberRepository.save(existing);
            }
        } else {
            newsletterSubscriberRepository.save(newsletterMapper.toEntity(normalizedEmail));
        }

        return newsletterMapper.toDto(normalizedEmail, alreadySubscribed);
    }
}
