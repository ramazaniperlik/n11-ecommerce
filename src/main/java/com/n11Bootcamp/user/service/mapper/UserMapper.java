package com.n11Bootcamp.user.service.mapper;

import com.n11Bootcamp.user.service.dto.request.UserCreateRequest;
import com.n11Bootcamp.user.service.dto.response.UserResponse;
import com.n11Bootcamp.user.service.entity.User;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {

    User toEntity(UserCreateRequest request);

    UserResponse toResponse(User user);
}