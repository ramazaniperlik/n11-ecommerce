package com.n11Bootcamp.payment_service.service;

import com.n11Bootcamp.payment_service.dto.CreatePaymentRequestDto;
import com.n11Bootcamp.payment_service.dto.CreatePaymentResponseDto;
import com.n11Bootcamp.payment_service.event.OrderCreatedEvent;

public interface PaymentService {

    CreatePaymentResponseDto createPayment(CreatePaymentRequestDto request, String authorizationHeader);

    CreatePaymentResponseDto createPaymentForOrder(OrderCreatedEvent event);
}
