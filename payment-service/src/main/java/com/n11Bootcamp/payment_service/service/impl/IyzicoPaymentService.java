package com.n11Bootcamp.payment_service.service.impl;

import com.iyzipay.Options;
import com.iyzipay.model.*;
import com.iyzipay.request.CreatePaymentRequest;
import com.n11Bootcamp.payment_service.config.properties.IyzicoProperties;
import com.n11Bootcamp.payment_service.dto.CreatePaymentRequestDto;
import com.n11Bootcamp.payment_service.dto.CreatePaymentResponseDto;
import com.n11Bootcamp.payment_service.dto.OrderCreateRequestDto;
import com.n11Bootcamp.payment_service.dto.OrderResponseDto;
import com.n11Bootcamp.payment_service.event.OrderCreatedEvent;
import com.n11Bootcamp.payment_service.mapper.IyzicoPaymentMapper;
import com.n11Bootcamp.payment_service.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
@RequiredArgsConstructor
public class IyzicoPaymentService implements PaymentService {

    private final IyzicoProperties iyzicoProperties;
    private final RestClient orderServiceRestClient;
    private final IyzicoPaymentMapper iyzicoPaymentMapper;

    @Override
    public CreatePaymentResponseDto createPayment(CreatePaymentRequestDto request, String authorizationHeader) {
        OrderResponseDto order = orderServiceRestClient.post()
                .uri("/api/v1/orders")
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                .body(OrderCreateRequestDto.builder().keycloakUserId(request.getKeycloakUserId()).build())
                .retrieve()
                .body(OrderResponseDto.class);

        if (order == null) {
            throw new IllegalStateException("Order service response is null");
        }

        Options options = new Options();
        options.setApiKey(iyzicoProperties.apiKey());
        options.setSecretKey(iyzicoProperties.secretKey());
        options.setBaseUrl(iyzicoProperties.baseUrl());

        CreatePaymentRequest iyzicoRequest = iyzicoPaymentMapper.toCreatePaymentRequest(request, order, defaultPaymentCard());

        Payment payment = Payment.create(iyzicoRequest, options);
        return iyzicoPaymentMapper.toCreatePaymentResponseDto(payment, payment);
    }

    @Override
    public CreatePaymentResponseDto createPaymentForOrder(OrderCreatedEvent event) {
        Options options = new Options();
        options.setApiKey(iyzicoProperties.apiKey());
        options.setSecretKey(iyzicoProperties.secretKey());
        options.setBaseUrl(iyzicoProperties.baseUrl());

        CreatePaymentRequest iyzicoRequest = iyzicoPaymentMapper.toCreatePaymentRequest(event, defaultPaymentCard());

        Payment payment = Payment.create(iyzicoRequest, options);
        return iyzicoPaymentMapper.toCreatePaymentResponseDto(payment, payment);
    }

    private PaymentCard defaultPaymentCard() {
        PaymentCard card = new PaymentCard();
        card.setCardHolderName("John Doe");
        card.setCardNumber("5528790000000008");
        card.setExpireMonth("12");
        card.setExpireYear("2030");
        card.setCvc("123");
        card.setRegisterCard(0);
        return card;
    }

}
