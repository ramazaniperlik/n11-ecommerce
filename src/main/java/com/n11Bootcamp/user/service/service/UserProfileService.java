package com.n11Bootcamp.user.service.service;

import com.n11Bootcamp.user.service.dto.response.UserProfileResponse;
import org.springframework.security.oauth2.jwt.Jwt;

public interface UserProfileService {

    UserProfileResponse getMe(Jwt jwt);
}