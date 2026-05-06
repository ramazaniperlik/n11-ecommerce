package com.n11Bootcamp.cart_service.mapper;

import com.n11Bootcamp.cart_service.dto.response.CartItemResponse;
import com.n11Bootcamp.cart_service.dto.response.CartResponse;
import com.n11Bootcamp.cart_service.entity.Cart;
import com.n11Bootcamp.cart_service.entity.CartItem;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CartMapper {
    default CartResponse toCartResponse(Cart cart) {
        return toCartResponse(cart, cart != null ? cart.getItems() : null);
    }

    default CartResponse toCartResponse(Cart cart, List<CartItem> items) {
        if (cart == null) {
            return null;
        }

        return CartResponse.builder()
                .id(cart.getId())
                .userId(cart.getUserId())
                .status(cart.getStatus())
                .totalPrice(cart.getTotalPrice())
                .createdAt(cart.getCreatedAt())
                .updatedAt(cart.getUpdatedAt())
                .items(toCartItemResponseList(items))
                .build();
    }

    CartItemResponse toCartItemResponse(CartItem cartItem);

    List<CartItemResponse> toCartItemResponseList(List<CartItem> items);
}
