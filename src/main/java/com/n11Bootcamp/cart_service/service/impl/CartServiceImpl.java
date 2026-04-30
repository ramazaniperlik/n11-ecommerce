package com.n11Bootcamp.cart_service.service.impl;

import com.n11Bootcamp.cart_service.dto.request.AddCartItemRequest;
import com.n11Bootcamp.cart_service.dto.request.UpdateCartItemRequest;
import com.n11Bootcamp.cart_service.dto.response.CartResponse;
import com.n11Bootcamp.cart_service.entity.Cart;
import com.n11Bootcamp.cart_service.entity.CartItem;
import com.n11Bootcamp.cart_service.exception.ResourceNotFoundException;
import com.n11Bootcamp.cart_service.mapper.CartMapper;
import com.n11Bootcamp.cart_service.repository.CartItemRepository;
import com.n11Bootcamp.cart_service.repository.CartRepository;
import com.n11Bootcamp.cart_service.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private static final String ACTIVE_STATUS = "ACTIVE";

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final CartMapper cartMapper;

    @Override
    @Transactional(readOnly = true)
    public CartResponse getCart(UUID userId) {
        Cart cart = getOrCreateActiveCart(userId);
        return cartMapper.toCartResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse addItem(UUID userId, AddCartItemRequest request) {
        Cart cart = getOrCreateActiveCart(userId);

        CartItem item = cartItemRepository.findByCartIdAndProductId(cart.getId(), request.getProductId())
                .orElseGet(() -> {
                    return CartItem.builder()
                            .cart(cart)
                            .productId(request.getProductId())
                            .productNameSnapshot(request.getProductNameSnapshot())
                            .productPriceSnapshot(request.getProductPriceSnapshot())
                            .quantity(0)
                            .build();
                });

        item.setProductNameSnapshot(request.getProductNameSnapshot());
        item.setProductPriceSnapshot(request.getProductPriceSnapshot());
        item.setQuantity(item.getQuantity() + request.getQuantity());

        cartItemRepository.save(item);
        return cartMapper.toCartResponse(cartRepository.findById(cart.getId()).orElseThrow());
    }

    @Override
    @Transactional
    public CartResponse updateItem(UUID userId, UUID itemId, UpdateCartItemRequest request) {
        Cart cart = getActiveCart(userId);
        CartItem item = cartItemRepository.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found: " + itemId));

        item.setQuantity(request.getQuantity());
        cartItemRepository.save(item);

        return cartMapper.toCartResponse(cartRepository.findById(cart.getId()).orElseThrow());
    }

    @Override
    @Transactional
    public void deleteItem(UUID userId, UUID itemId) {
        Cart cart = getActiveCart(userId);
        CartItem item = cartItemRepository.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found: " + itemId));
        cartItemRepository.delete(item);
    }

    @Override
    @Transactional
    public void deleteCart(UUID userId) {
        Cart cart = getActiveCart(userId);
        cartRepository.delete(cart);
    }

    private Cart getActiveCart(UUID userId) {
        return cartRepository.findByUserIdAndStatus(userId, ACTIVE_STATUS)
                .orElseThrow(() -> new ResourceNotFoundException("Active cart not found for user: " + userId));
    }

    private Cart getOrCreateActiveCart(UUID userId) {
        return cartRepository.findByUserIdAndStatus(userId, ACTIVE_STATUS)
                .orElseGet(() -> {
                    Cart cart = Cart.builder()
                            .userId(userId)
                            .status(ACTIVE_STATUS)
                            .build();
                    return cartRepository.save(cart);
                });
    }
}
