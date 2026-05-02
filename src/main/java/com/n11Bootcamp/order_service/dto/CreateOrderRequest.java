package com.n11Bootcamp.order_service.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateOrderRequest(
        @NotNull UUID keycloakUserId
) {
}
