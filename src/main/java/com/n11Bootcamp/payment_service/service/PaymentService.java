package com.n11Bootcamp.payment_service.service;

import com.n11Bootcamp.payment_service.dto.CreatePaymentRequestDto;
import com.n11Bootcamp.payment_service.dto.CreatePaymentResponseDto;

public interface PaymentService {

    CreatePaymentResponseDto createPayment(CreatePaymentRequestDto request, String authorizationHeader);
}
