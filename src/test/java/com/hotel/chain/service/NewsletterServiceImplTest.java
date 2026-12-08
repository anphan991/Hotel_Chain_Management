package com.hotel.chain.service;

import com.hotel.chain.dto.request.NewsletterSubscribeRequest;
import com.hotel.chain.dto.response.NewsletterSubscribeResponseDTO;
import com.hotel.chain.entity.NewsletterSubscriber;
import com.hotel.chain.mapper.NewsletterMapper;
import com.hotel.chain.repository.NewsletterSubscriberRepository;
import com.hotel.chain.service.impl.NewsletterServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NewsletterServiceImplTest {

    @Mock
    private NewsletterSubscriberRepository newsletterSubscriberRepository;

    @Test
    void subscribeCreatesNewNormalizedSubscriberWhenAbsent() {
        NewsletterServiceImpl service = new NewsletterServiceImpl(newsletterSubscriberRepository, new NewsletterMapper());
        when(newsletterSubscriberRepository.findByEmailIgnoreCase("khach@utehotel.vn")).thenReturn(Optional.empty());

        NewsletterSubscribeResponseDTO res = service.subscribe(
            NewsletterSubscribeRequest.builder().email("  Khach@UTEHotel.vn  ").build()
        );

        ArgumentCaptor<NewsletterSubscriber> captor = ArgumentCaptor.forClass(NewsletterSubscriber.class);
        verify(newsletterSubscriberRepository).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("khach@utehotel.vn");
        assertThat(captor.getValue().getIsActive()).isTrue();
        assertThat(res.getEmail()).isEqualTo("khach@utehotel.vn");
        assertThat(res.isSubscribed()).isTrue();
        assertThat(res.isAlreadySubscribed()).isFalse();
    }

    @Test
    void subscribeReturnsAlreadySubscribedWithoutSavingWhenAlreadyActive() {
        NewsletterServiceImpl service = new NewsletterServiceImpl(newsletterSubscriberRepository, new NewsletterMapper());
        NewsletterSubscriber existing = NewsletterSubscriber.builder().email("khach@utehotel.vn").isActive(true).build();
        when(newsletterSubscriberRepository.findByEmailIgnoreCase("khach@utehotel.vn")).thenReturn(Optional.of(existing));

        NewsletterSubscribeResponseDTO res = service.subscribe(
            NewsletterSubscribeRequest.builder().email("khach@utehotel.vn").build()
        );

        verify(newsletterSubscriberRepository, never()).save(any());
        assertThat(res.isAlreadySubscribed()).isTrue();
    }

    @Test
    void subscribeReactivatesExistingInactiveSubscriber() {
        NewsletterServiceImpl service = new NewsletterServiceImpl(newsletterSubscriberRepository, new NewsletterMapper());
        NewsletterSubscriber inactive = NewsletterSubscriber.builder().email("khach@utehotel.vn").isActive(false).build();
        when(newsletterSubscriberRepository.findByEmailIgnoreCase("khach@utehotel.vn")).thenReturn(Optional.of(inactive));

        NewsletterSubscribeResponseDTO res = service.subscribe(
            NewsletterSubscribeRequest.builder().email("khach@utehotel.vn").build()
        );

        assertThat(inactive.getIsActive()).isTrue();
        verify(newsletterSubscriberRepository).save(inactive);
        assertThat(res.isAlreadySubscribed()).isFalse();
    }
}
