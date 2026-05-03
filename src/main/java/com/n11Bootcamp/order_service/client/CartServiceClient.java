package com.n11Bootcamp.order_service.client;

import com.n11Bootcamp.order_service.dto.CartResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
public class CartServiceClient {

    private final RestClient restClient;

    public CartServiceClient(RestClient.Builder restClientBuilder,
                             @Value("${services.cart-service.url}") String cartServiceBaseUrl) {
        this.restClient = restClientBuilder
                .baseUrl(cartServiceBaseUrl)
                .build();
    }

    public CartResponse getCartById(UUID userId, String authorizationHeader) {

        return restClient.get()
                .uri("/api/v1/cart")
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                .header("user-id", userId.toString())
                .retrieve()
                .body(CartResponse.class);
    }
}
