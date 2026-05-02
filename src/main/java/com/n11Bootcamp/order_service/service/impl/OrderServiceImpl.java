package com.n11Bootcamp.order_service.service.impl;

import com.n11Bootcamp.order_service.client.CartServiceClient;
import com.n11Bootcamp.order_service.client.UserServiceClient;
import com.n11Bootcamp.order_service.dto.CartResponse;
import com.n11Bootcamp.order_service.dto.CreateOrderRequest;
import com.n11Bootcamp.order_service.dto.OrderResponse;
import com.n11Bootcamp.order_service.dto.UserResponse;
import com.n11Bootcamp.order_service.entity.Order;
import com.n11Bootcamp.order_service.entity.OrderStatus;
import com.n11Bootcamp.order_service.exception.BusinessException;
import com.n11Bootcamp.order_service.mapper.OrderMapper;
import com.n11Bootcamp.order_service.repository.OrderRepository;
import com.n11Bootcamp.order_service.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final UserServiceClient userServiceClient;
    private final CartServiceClient cartServiceClient;


    @Value("${services.user-service.url:http://localhost:8081}")
    private String userServiceUrl;

    @Value("${services.cart-service.url:http://localhost:8082}")
    private String cartServiceUrl;

    @Override
    public OrderResponse createOrder(CreateOrderRequest request, String authorizationHeader) {
        UserResponse user = userServiceClient.getUserById(request.keycloakUserId(), authorizationHeader);
        CartResponse cart = cartServiceClient.getCartById(request.keycloakUserId(), authorizationHeader);

        if (!cart.userId().equals(request.keycloakUserId())) {
            throw new BusinessException("Cart does not belong to requested user");
        }

        Order existingCreatedOrder = orderRepository
                .findFirstByUserIdAndCartIdAndStatus(user.id(), cart.id(), OrderStatus.CREATED)
                .orElse(null);

        if (existingCreatedOrder != null) {
            existingCreatedOrder.setUserEmail(user.email());
            existingCreatedOrder.setUserFullName(user.firstName() + " " + user.lastName());
            existingCreatedOrder.setPhoneNumber(user.phoneNumber());
            existingCreatedOrder.setAddress(user.address());
            existingCreatedOrder.setTotalPrice(cart.totalPrice());

            Order updatedOrder = orderRepository.save(existingCreatedOrder);
            return orderMapper.toResponse(updatedOrder);
        }

        Order order = Order.builder()
                .userId(user.id())
                .userEmail(user.email())
                .userFullName(user.firstName() + " " + user.lastName())
                .phoneNumber(user.phoneNumber())
                .address(user.address())
                .cartId(cart.id())
                .totalPrice(cart.totalPrice())
                .status(OrderStatus.CREATED)
                .createdAt(LocalDateTime.now())
                .build();

        Order savedOrder = orderRepository.save(order);
        return orderMapper.toResponse(savedOrder);
    }
}
