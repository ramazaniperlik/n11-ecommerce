package com.n11Bootcamp.payment_service.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "iyzico")
public record IyzicoProperties(
        String apiKey,
        String secretKey,
        String baseUrl
) {
}
