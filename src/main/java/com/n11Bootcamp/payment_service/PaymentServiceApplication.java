package com.n11Bootcamp.payment_service;

import com.n11Bootcamp.payment_service.config.properties.IyzicoProperties;
import com.n11Bootcamp.payment_service.config.properties.OrderServiceProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.n11Bootcamp.payment_service")
@EnableConfigurationProperties({IyzicoProperties.class, OrderServiceProperties.class})
@EnableScheduling
public class PaymentServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(PaymentServiceApplication.class, args);
	}

}
