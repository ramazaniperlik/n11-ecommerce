package com.n11Bootcamp.user.service.mapper;

import com.n11Bootcamp.user.service.dto.request.UserCreateRequest;
import com.n11Bootcamp.user.service.dto.response.UserProfileResponse;
import com.n11Bootcamp.user.service.entity.UserProfile;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserProfile toEntity(UserCreateRequest request);

    UserProfileResponse toResponse(UserProfile userProfile);

    // 🔥 Lazy create için (JWT'den gelen veriler)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "keycloakUserId", source = "keycloakUserId")
    @Mapping(target = "email", source = "email")
    @Mapping(target = "firstName", source = "firstName")
    @Mapping(target = "lastName", source = "lastName")
    @Mapping(target = "status", constant = "ACTIVE")
    @Mapping(target = "createdAt", expression = "java(java.time.LocalDateTime.now())")
    @Mapping(target = "updatedAt", expression = "java(java.time.LocalDateTime.now())")
    UserProfile fromJwt(String keycloakUserId, String email, String firstName, String lastName);
}