package com.n11Bootcamp.order_service.service;

import com.n11Bootcamp.order_service.dto.CreateOrderRequest;
import com.n11Bootcamp.order_service.dto.OrderResponse;

public interface OrderService {

    OrderResponse createOrder(CreateOrderRequest request, String authorizationHeader);
}
