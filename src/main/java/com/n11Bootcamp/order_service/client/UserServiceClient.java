package com.n11Bootcamp.order_service.client;

import com.n11Bootcamp.order_service.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class UserServiceClient {

    private final RestClient restClient;

    @Value("${services.user-service.url}")
    private String userServiceBaseUrl;

    public UserResponse getUserById(UUID userId, String authorizationHeader) {

        return restClient.get()
                .uri(userServiceBaseUrl + "/api/v1/users/" + userId)
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                .retrieve()
                .body(UserResponse.class);
    }
}
