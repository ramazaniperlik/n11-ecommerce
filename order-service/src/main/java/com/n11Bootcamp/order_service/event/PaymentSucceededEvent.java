package com.n11Bootcamp.order_service.event;

import java.util.UUID;

public record PaymentSucceededEvent(
        UUID orderId,
        String transactionId
) {
}
