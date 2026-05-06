package com.n11Bootcamp.payment_service.dto;

import java.math.BigDecimal;

public record OrderResponseDto(
        String id,
        String userId,
        String userEmail,
        String userFullName,
        String phoneNumber,
        String address,
        String cartId,
        BigDecimal totalPrice,
        String status,
        String createdAt
) {
}
