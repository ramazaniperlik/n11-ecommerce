package com.n11Bootcamp.cart_service.controller;

import com.n11Bootcamp.cart_service.dto.request.AddCartItemRequest;
import com.n11Bootcamp.cart_service.dto.request.PatchCartItemQuantityRequest;
import com.n11Bootcamp.cart_service.dto.request.UpdateCartItemRequest;
import com.n11Bootcamp.cart_service.dto.response.CartResponse;
import com.n11Bootcamp.cart_service.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ResponseEntity<CartResponse> getCart(@RequestHeader("user-id") UUID userId) {
        return ResponseEntity.ok(cartService.getCart(userId));
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addItem(
            @RequestHeader("user-id") UUID userId,
            @Valid @RequestBody AddCartItemRequest request) {
        return ResponseEntity.ok(cartService.addItem(userId, request));
    }

    @PutMapping("/items/{itemId}")
    public ResponseEntity<CartResponse> updateItem(
            @RequestHeader("user-id") UUID userId,
            @PathVariable UUID itemId,
            @Valid @RequestBody UpdateCartItemRequest request) {
        return ResponseEntity.ok(cartService.updateItem(userId, itemId, request));
    }

    @PatchMapping("/items/{productId}/quantity")
    public ResponseEntity<CartResponse> patchItemQuantity(
            @RequestHeader("user-id") UUID userId,
            @PathVariable UUID productId,
            @Valid @RequestBody PatchCartItemQuantityRequest request) {
        return ResponseEntity.ok(cartService.patchItemQuantity(userId, productId, request));
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteCart(@RequestHeader("user-id") UUID userId) {
        cartService.deleteCart(userId);
        return ResponseEntity.noContent().build();
    }
}
