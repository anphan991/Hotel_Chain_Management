package com.hotel.chain.mapper;

import com.hotel.chain.dto.response.NewsletterSubscribeResponseDTO;
import com.hotel.chain.entity.NewsletterSubscriber;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NewsletterMapperTest {

    private final NewsletterMapper mapper = new NewsletterMapper();

    @Test
    void toEntitySetsNormalizedEmailAndActive() {
        NewsletterSubscriber entity = mapper.toEntity("guest@utehotel.vn");

        assertThat(entity.getEmail()).isEqualTo("guest@utehotel.vn");
        assertThat(entity.getIsActive()).isTrue();
    }

    @Test
    void toDtoMapsSubscribedState() {
        NewsletterSubscribeResponseDTO dto = mapper.toDto("guest@utehotel.vn", true);

        assertThat(dto.getEmail()).isEqualTo("guest@utehotel.vn");
        assertThat(dto.isSubscribed()).isTrue();
        assertThat(dto.isAlreadySubscribed()).isTrue();
    }
}
