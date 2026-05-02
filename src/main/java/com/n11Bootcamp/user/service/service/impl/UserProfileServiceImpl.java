package com.n11Bootcamp.user.service.service.impl;

import com.n11Bootcamp.user.service.dto.response.UserProfileResponse;
import com.n11Bootcamp.user.service.entity.UserProfile;
import com.n11Bootcamp.user.service.exception.UserNotFoundException;
import com.n11Bootcamp.user.service.mapper.UserMapper;
import com.n11Bootcamp.user.service.repository.UserProfileRepository;
import com.n11Bootcamp.user.service.service.UserProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserProfileServiceImpl implements UserProfileService {

    private final UserProfileRepository userProfileRepository;
    private final UserMapper userMapper;

    @Override
    public UserProfileResponse getMe(Jwt jwt) {

        String keycloakUserId = jwt.getSubject();
        UUID keycloakUserUUID = UUID.fromString(keycloakUserId);
        String email = jwt.getClaimAsString("email");
        String firstName = jwt.getClaimAsString("given_name");
        String lastName = jwt.getClaimAsString("family_name");
        String phoneNumber = jwt.getClaimAsString("phoneNumber");
        String address = jwt.getClaimAsString("address");

        UserProfile user = userProfileRepository.findByKeycloakUserId(keycloakUserUUID).orElseGet(
                () -> userProfileRepository.save(userMapper.fromJwt(keycloakUserId, email, firstName, lastName,
                        phoneNumber, address)));

        return userMapper.toResponse(user);
    }

    @Override
    public UserProfileResponse getById(UUID userId) {
        UserProfile userProfile = userProfileRepository.findByKeycloakUserId(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + userId));

        return userMapper.toResponse(userProfile);
    }
}