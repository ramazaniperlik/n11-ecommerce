package com.n11Bootcamp.cart_service.client;

import com.n11Bootcamp.cart_service.dto.response.ProductResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ProductServiceClient {

    private final RestClient restClient;

    @Value("${services.product-service.base-url}")
    private String productServiceBaseUrl;

    public ProductResponse getProductById(UUID productId) {
        return restClient.get()
                .uri(productServiceBaseUrl + "/api/v1/products/" + productId)
                .retrieve()
                .body(ProductResponse.class);
    }
}
