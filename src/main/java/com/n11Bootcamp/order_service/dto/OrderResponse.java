package com.n11Bootcamp.order_service.dto;

import com.n11Bootcamp.order_service.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record OrderResponse(
        Long id,
        UUID userId,
        String userEmail,
        String userFullName,
        String phoneNumber,
        String address,
        UUID cartId,
        BigDecimal totalPrice,
        OrderStatus status,
        LocalDateTime createdAt
) {
}
