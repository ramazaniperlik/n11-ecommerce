package com.n11Bootcamp.payment_service.config.client;

import com.n11Bootcamp.payment_service.config.properties.OrderServiceProperties;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    @LoadBalanced
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    public RestClient orderServiceRestClient(
            RestClient.Builder restClientBuilder,
            OrderServiceProperties orderServiceProperties
    ) {
        return restClientBuilder
                .baseUrl(orderServiceProperties.baseUrl())
                .build();
    }
}
