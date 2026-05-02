package com.n11Bootcamp.order_service.client;

import com.n11Bootcamp.order_service.dto.CartResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CartServiceClient {

    private final RestClient restClient;

    @Value("${services.cart-service.url}")
    private String cartServiceBaseUrl;

    public CartResponse getCartById(UUID userId, String authorizationHeader) {

        return restClient.get()
                .uri(cartServiceBaseUrl + "/api/v1/cart")
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                .header("user-id", userId.toString())
                .retrieve()
                .body(CartResponse.class);
    }
}
