package com.n11Bootcamp.order_service.service;

import com.n11Bootcamp.order_service.dto.CreateOrderRequest;
import com.n11Bootcamp.order_service.dto.OrderResponse;
import com.n11Bootcamp.order_service.dto.OrderStatusResponse;

import java.util.UUID;

public interface OrderService {

    OrderResponse createOrder(CreateOrderRequest request, String authorizationHeader);

    void publishOrderPaymentRequestedEvent(UUID orderId, String authorizationHeader);

    OrderStatusResponse getOrderStatus(UUID orderId);
}
