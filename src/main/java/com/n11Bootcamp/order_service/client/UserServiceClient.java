package com.n11Bootcamp.order_service.client;

import com.n11Bootcamp.order_service.dto.UserResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
public class UserServiceClient {

    private final RestClient restClient;

    public UserServiceClient(RestClient.Builder restClientBuilder,
                             @Value("${services.user-service.url}") String userServiceBaseUrl) {
        this.restClient = restClientBuilder
                .baseUrl(userServiceBaseUrl)
                .build();
    }

    public UserResponse getUserById(UUID userId, String authorizationHeader) {

        return restClient.get()
                .uri("/api/v1/users/{userId}", userId)
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                .retrieve()
                .body(UserResponse.class);
    }
}
