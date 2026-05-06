package com.n11Bootcamp.order_service.event;

import java.util.UUID;

public record PaymentFailedEvent(
        UUID orderId,
        String reason
) {
}
