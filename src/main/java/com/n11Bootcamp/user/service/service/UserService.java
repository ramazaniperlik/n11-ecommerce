package com.n11Bootcamp.user.service.service;

import com.n11Bootcamp.user.service.dto.request.UserCreateRequest;
import com.n11Bootcamp.user.service.dto.response.UserResponse;

import java.util.List;

public interface UserService {

    UserResponse create(UserCreateRequest request);

    UserResponse getById(Long id);

    List<UserResponse> getAll();
}