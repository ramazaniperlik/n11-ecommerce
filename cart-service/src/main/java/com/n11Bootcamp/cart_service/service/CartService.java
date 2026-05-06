package com.n11Bootcamp.cart_service.service;

import com.n11Bootcamp.cart_service.dto.request.AddCartItemRequest;
import com.n11Bootcamp.cart_service.dto.request.PatchCartItemQuantityRequest;
import com.n11Bootcamp.cart_service.dto.request.UpdateCartItemRequest;
import com.n11Bootcamp.cart_service.dto.response.CartResponse;
import java.util.UUID;

public interface CartService {
    CartResponse getCart(UUID userId);

    CartResponse addItem(UUID userId, AddCartItemRequest request);

    CartResponse updateItem(UUID userId, UUID itemId, UpdateCartItemRequest request);

    CartResponse patchItemQuantity(UUID userId, UUID productId, PatchCartItemQuantityRequest request);

    void deleteCart(UUID userId);
}
