package com.hotel.chain.service;

import com.hotel.chain.dto.response.WishlistItemDTO;
import com.hotel.chain.dto.response.WishlistToggleResponseDTO;

import java.util.List;

public interface WishlistService {

    List<WishlistItemDTO> getWishlistItems(Long authenticatedAccountId);

    List<Long> getWishlistRoomTypeIds(Long authenticatedAccountId);

    WishlistToggleResponseDTO toggleWishlist(Long roomTypeId, Long authenticatedAccountId);

    List<WishlistItemDTO> syncWishlist(List<Long> roomTypeIds, Long authenticatedAccountId);
}
