package com.n11Bootcamp.user.service.dto.response;

import jakarta.persistence.Column;

import java.time.LocalDateTime;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        String password,
        LocalDateTime createdAt
) {
}
