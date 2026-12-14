package com.hotel.chain.service;

import com.hotel.chain.dto.request.NewsletterSubscribeRequest;
import com.hotel.chain.dto.response.NewsletterSubscribeResponseDTO;

/**
 * Service quản lý đăng ký nhận bản tin ưu đãi (PUB06).
 */
public interface NewsletterService {

    NewsletterSubscribeResponseDTO subscribe(NewsletterSubscribeRequest request);
}
