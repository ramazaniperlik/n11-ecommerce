package com.n11Bootcamp.cart_service.service.impl;

import com.n11Bootcamp.cart_service.client.ProductServiceClient;
import com.n11Bootcamp.cart_service.dto.request.AddCartItemRequest;
import com.n11Bootcamp.cart_service.dto.request.PatchCartItemQuantityRequest;
import com.n11Bootcamp.cart_service.dto.request.UpdateCartItemRequest;
import com.n11Bootcamp.cart_service.dto.response.CartResponse;
import com.n11Bootcamp.cart_service.dto.response.ProductResponse;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private static final String ACTIVE_STATUS = "ACTIVE";

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final CartMapper cartMapper;
    private final ProductServiceClient productServiceClient;

    @Override
    @Transactional(readOnly = true)
    public CartResponse getCart(UUID userId) {
        Cart cart = getOrCreateActiveCart(userId);
        return buildCartResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse addItem(UUID userId, AddCartItemRequest request) {
        Cart cart = getOrCreateActiveCart(userId);
        ProductResponse product = productServiceClient.getProductById(request.getProductId());

        CartItem item = getOrCreateCartItem(cart, request.getProductId(), product);

        item.setProductNameSnapshot(product.getName());
        item.setProductPriceSnapshot(product.getPrice());
        item.setImageUrl(product.getImageUrl());
        item.setQuantity(item.getQuantity() + request.getQuantity());

        cartItemRepository.save(item);
        refreshCartTotalPrice(cart);
        return buildCartResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse updateItem(UUID userId, UUID itemId, UpdateCartItemRequest request) {
        Cart cart = getActiveCart(userId);
        CartItem item = cartItemRepository.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found: " + itemId));

        item.setQuantity(request.getQuantity());
        cartItemRepository.save(item);
        refreshCartTotalPrice(cart);

        return buildCartResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse patchItemQuantity(UUID userId, UUID productId, PatchCartItemQuantityRequest request) {
        Cart cart = getActiveCart(userId);
        CartItem item = getExistingCartItem(cart, productId);

        int current = item.getQuantity();
        int amount = request.getAmount();

        int next = switch (request.getOperation()) {
            case INCREASE -> current + amount;
            case DECREASE -> Math.max(0, current - amount);
        };

        item.setQuantity(next);
        cartItemRepository.save(item);
        refreshCartTotalPrice(cart);
        return buildCartResponse(cart);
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

    private void refreshCartTotalPrice(Cart cart) {
        List<CartItem> items = cartItemRepository.findAllByCartIdAndQuantityGreaterThan(cart.getId(), 0);
        cart.setTotalPrice(calculateTotalPrice(items));
        cartRepository.save(cart);
    }

    private BigDecimal calculateTotalPrice(List<CartItem> items) {
        return items.stream()
                .map(item -> item.getProductPriceSnapshot().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private CartResponse buildCartResponse(Cart cart) {
        List<CartItem> items = cartItemRepository.findAllByCartIdAndQuantityGreaterThan(cart.getId(), 0);
        cart.setTotalPrice(calculateTotalPrice(items));
        return cartMapper.toCartResponse(cart, items);
    }

    private CartItem getOrCreateCartItem(Cart cart, UUID productId, ProductResponse product) {
        List<CartItem> sameProductItems = cartItemRepository.findAllByCartIdAndProductId(cart.getId(), productId);

        if (sameProductItems.isEmpty()) {
            return CartItem.builder()
                    .cart(cart)
                    .productId(productId)
                    .productNameSnapshot(product.getName())
                    .productPriceSnapshot(product.getPrice())
                    .imageUrl(product.getImageUrl())
                    .quantity(0)
                    .build();
        }

        return mergeDuplicateItems(sameProductItems);
    }

    private CartItem getExistingCartItem(Cart cart, UUID productId) {
        List<CartItem> sameProductItems = cartItemRepository.findAllByCartIdAndProductId(cart.getId(), productId);
        if (sameProductItems.isEmpty()) {
            throw new ResourceNotFoundException("Cart item not found for productId: " + productId);
        }

        return mergeDuplicateItems(sameProductItems);
    }

    private CartItem mergeDuplicateItems(List<CartItem> items) {
        CartItem keeper = items.get(0);
        if (items.size() == 1) {
            return keeper;
        }

        int mergedQuantity = items.stream()
                .mapToInt(CartItem::getQuantity)
                .sum();

        keeper.setQuantity(mergedQuantity);
        cartItemRepository.save(keeper);

        for (int i = 1; i < items.size(); i++) {
            cartItemRepository.delete(items.get(i));
        }

        return keeper;
    }
}
