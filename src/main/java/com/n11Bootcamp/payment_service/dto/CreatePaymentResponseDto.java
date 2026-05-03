package com.n11Bootcamp.payment_service.dto;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record CreatePaymentResponseDto(
        String status,
        String paymentId,
        String conversationId,
        BigDecimal price,
        BigDecimal paidPrice,
        String currency,
        String authCode,
        String phase,
        Integer fraudStatus,
        String errorCode,
        String errorMessage,
        String errorGroup
) {
}
