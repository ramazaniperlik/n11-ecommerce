package com.n11Bootcamp.cart_service.mapper;

import com.n11Bootcamp.cart_service.dto.response.CartItemResponse;
import com.n11Bootcamp.cart_service.dto.response.CartResponse;
import com.n11Bootcamp.cart_service.entity.Cart;
import com.n11Bootcamp.cart_service.entity.CartItem;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CartMapper {
    CartResponse toCartResponse(Cart cart);

    CartItemResponse toCartItemResponse(CartItem cartItem);

    List<CartItemResponse> toCartItemResponseList(List<CartItem> items);
}
