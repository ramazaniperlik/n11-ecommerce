package com.n11Bootcamp.cart_service.client;

import com.n11Bootcamp.cart_service.dto.response.ProductResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
public class ProductServiceClient {

    private final RestClient restClient;

    public ProductServiceClient(
            RestClient.Builder builder,
            @Value("${services.product-service.base-url}") String baseUrl
    ) {
        this.restClient = builder
                .baseUrl(baseUrl)
                .build();
    }

    public ProductResponse getProductById(UUID productId) {
        return restClient.get()
                .uri("/api/v1/products/{productId}", productId)
                .retrieve()
                .body(ProductResponse.class);
    }
}
