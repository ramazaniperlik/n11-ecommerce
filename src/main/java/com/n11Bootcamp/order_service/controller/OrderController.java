package com.n11Bootcamp.order_service.controller;

import com.n11Bootcamp.order_service.dto.CreateOrderRequest;
import com.n11Bootcamp.order_service.dto.OrderResponse;
import com.n11Bootcamp.order_service.dto.OrderStatusResponse;
import com.n11Bootcamp.order_service.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createOrder(@Valid @RequestBody CreateOrderRequest request,
                                     @RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader) {
        return orderService.createOrder(request, authorizationHeader);
    }

    @PostMapping("/{orderId}/publish-payment-requested")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void publishPaymentRequested(@PathVariable UUID orderId,
                                        @RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader) {
        orderService.publishOrderPaymentRequestedEvent(orderId, authorizationHeader);
    }

    @GetMapping("/{orderId}/status")
    public OrderStatusResponse getOrderStatus(@PathVariable UUID orderId) {
        return orderService.getOrderStatus(orderId);
    }
}
