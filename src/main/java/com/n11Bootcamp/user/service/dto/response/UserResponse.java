package com.n11Bootcamp.user.service.dto.response;

public record UserResponse(
        Long id,
        String firstName,
        String lastName,
        String email
) {
}
