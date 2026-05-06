package com.n11Bootcamp.payment_service.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record PaymentSucceededEvent(
        UUID orderId,
        UUID userId,
        UUID cartId,
        BigDecimal amount,
        String paymentId,
        LocalDateTime paidAt,
        String status
) {
}
