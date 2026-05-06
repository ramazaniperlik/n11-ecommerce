package com.n11Bootcamp.order_service.dto;

import com.n11Bootcamp.order_service.entity.OrderStatus;

import java.util.UUID;

public record OrderStatusResponse(
        UUID orderId,
        OrderStatus status,
        String message
) {
}
