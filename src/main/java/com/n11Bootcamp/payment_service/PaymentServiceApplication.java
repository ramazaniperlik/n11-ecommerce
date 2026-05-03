package com.n11Bootcamp.payment_service;

import com.n11Bootcamp.payment_service.config.IyzicoProperties;
import com.n11Bootcamp.payment_service.config.OrderServiceProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({IyzicoProperties.class, OrderServiceProperties.class})
public class PaymentServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(PaymentServiceApplication.class, args);
	}

}
