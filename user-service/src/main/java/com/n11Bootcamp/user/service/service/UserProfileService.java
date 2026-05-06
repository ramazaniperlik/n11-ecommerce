package com.n11Bootcamp.user.service.service;

import com.n11Bootcamp.user.service.dto.response.UserProfileResponse;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

public interface UserProfileService {

    UserProfileResponse getMe(Jwt jwt);

    UserProfileResponse getById(UUID userId);
}