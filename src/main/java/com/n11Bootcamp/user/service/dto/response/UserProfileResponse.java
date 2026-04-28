package com.n11Bootcamp.user.service.dto.response;

import com.n11Bootcamp.user.service.entity.enums.UserStatus;

import java.util.UUID;

public record UserProfileResponse(
        UUID id,
        String keycloakUserId,
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        UserStatus status
) {
}
