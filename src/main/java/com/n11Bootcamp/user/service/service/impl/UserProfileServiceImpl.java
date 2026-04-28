package com.n11Bootcamp.user.service.service.impl;

import com.n11Bootcamp.user.service.dto.response.UserProfileResponse;
import com.n11Bootcamp.user.service.entity.UserProfile;
import com.n11Bootcamp.user.service.mapper.UserMapper;
import com.n11Bootcamp.user.service.repository.UserProfileRepository;
import com.n11Bootcamp.user.service.service.UserProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserProfileServiceImpl implements UserProfileService {

    private final UserProfileRepository userProfileRepository;
    private final UserMapper userMapper;

    @Override
    public UserProfileResponse getMe(Jwt jwt) {

        String keycloakUserId = jwt.getSubject();
        String email = jwt.getClaimAsString("email");
        String firstName = jwt.getClaimAsString("given_name");
        String lastName = jwt.getClaimAsString("family_name");

        UserProfile user = userProfileRepository.findByKeycloakUserId(keycloakUserId).orElseGet(
                () -> userProfileRepository.save(userMapper.fromJwt(keycloakUserId, email, firstName, lastName)));

        return userMapper.toResponse(user);
    }
}