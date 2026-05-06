package com.n11Bootcamp.user.service.controller;

import com.n11Bootcamp.user.service.dto.response.UserProfileResponse;
import com.n11Bootcamp.user.service.service.UserProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserProfileService userProfileService;

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getMe(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(userProfileService.getMe(jwt));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<UserProfileResponse> getById(@PathVariable UUID userId) {
        return ResponseEntity.ok(userProfileService.getById(userId));
    }
}