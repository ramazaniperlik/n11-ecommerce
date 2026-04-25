package com.n11Bootcamp.user.service.service;

import com.n11Bootcamp.user.service.dto.request.UserCreateRequest;
import com.n11Bootcamp.user.service.dto.response.UserResponse;

import java.util.List;
import java.util.UUID;

public interface UserService {

    UserResponse create(UserCreateRequest request);

    UserResponse getById(UUID id);

    List<UserResponse> getAll();
}