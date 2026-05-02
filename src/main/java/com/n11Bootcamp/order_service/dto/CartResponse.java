package com.n11Bootcamp.order_service.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CartResponse(
        UUID id,
        UUID userId,
        BigDecimal totalPrice
) {
}
