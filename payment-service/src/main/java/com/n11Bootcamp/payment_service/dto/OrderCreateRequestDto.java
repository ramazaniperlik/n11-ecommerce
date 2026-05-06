package com.n11Bootcamp.payment_service.dto;

import lombok.Builder;

@Builder
public record OrderCreateRequestDto(
        String keycloakUserId
) {
}
