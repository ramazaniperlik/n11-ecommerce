package com.n11Bootcamp.user.service.mapper;

import com.n11Bootcamp.user.service.dto.response.UserProfileResponse;
import com.n11Bootcamp.user.service.entity.UserProfile;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserProfileResponse toResponse(UserProfile userProfile);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "keycloakUserId", source = "keycloakUserId")
    @Mapping(target = "email", source = "email")
    @Mapping(target = "firstName", source = "firstName")
    @Mapping(target = "lastName", source = "lastName")
    @Mapping(target = "phoneNumber", source = "phoneNumber")
    @Mapping(target = "address", source = "address")
    @Mapping(target = "status", constant = "ACTIVE")
    UserProfile fromJwt(String keycloakUserId, String email, String firstName, String lastName,
                        String phoneNumber, String address);
}