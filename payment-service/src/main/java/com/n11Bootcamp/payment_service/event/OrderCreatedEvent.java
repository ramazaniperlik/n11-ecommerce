package com.n11Bootcamp.payment_service.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record OrderCreatedEvent(
        UUID orderId,
        UUID userId,
        UUID cartId,
        BigDecimal totalPrice,
        String userEmail,
        String userFullName,
        String address,
        String phoneNumber,
        LocalDateTime createdAt,
        String status
) {
}
