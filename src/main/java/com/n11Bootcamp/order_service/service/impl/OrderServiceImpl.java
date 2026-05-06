package com.n11Bootcamp.order_service.service.impl;

import com.n11Bootcamp.order_service.client.CartServiceClient;
import com.n11Bootcamp.order_service.client.UserServiceClient;
import com.n11Bootcamp.order_service.dto.CartResponse;
import com.n11Bootcamp.order_service.dto.CreateOrderRequest;
import com.n11Bootcamp.order_service.dto.OrderResponse;
import com.n11Bootcamp.order_service.dto.OrderStatusResponse;
import com.n11Bootcamp.order_service.dto.UserResponse;
import com.n11Bootcamp.order_service.entity.Order;
import com.n11Bootcamp.order_service.entity.OrderStatus;
import com.n11Bootcamp.order_service.entity.OutboxEvent;
import com.n11Bootcamp.order_service.entity.OutboxStatus;
import com.n11Bootcamp.order_service.exception.BusinessException;
import com.n11Bootcamp.order_service.mapper.OrderMapper;
import com.n11Bootcamp.order_service.repository.OutboxEventRepository;
import com.n11Bootcamp.order_service.repository.OrderRepository;
import com.n11Bootcamp.order_service.service.OrderService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final UserServiceClient userServiceClient;
    private final CartServiceClient cartServiceClient;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    @Value("${app.kafka.topics.order-created}")
    private String orderPaymentRequestedTopic;

    @Override
    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request, String authorizationHeader) {
        UserResponse user = userServiceClient.getUserById(request.keycloakUserId(), authorizationHeader);
        CartResponse cart = cartServiceClient.getCartById(request.keycloakUserId(), authorizationHeader);

        if (!cart.userId().equals(request.keycloakUserId())) {
            throw new BusinessException("Cart does not belong to requested user");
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
        log.info("New order created. orderId={}, userId={}, cartId={}",
                savedOrder.getId(), savedOrder.getUserId(), savedOrder.getCartId());

        return orderMapper.toResponse(savedOrder);
    }

    @Override
    @Transactional
    public void publishOrderPaymentRequestedEvent(java.util.UUID orderId, String authorizationHeader) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("Order not found: " + orderId));

        order.setStatus(OrderStatus.PAYMENT_PENDING);
        orderRepository.save(order);

        saveOutboxEvent(order);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderStatusResponse getOrderStatus(java.util.UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("Order not found: " + orderId));

        return new OrderStatusResponse(order.getId(), order.getStatus(), buildStatusMessage(order.getStatus()));
    }

    private void saveOutboxEvent(Order order) {
        try {
            String payload = objectMapper.writeValueAsString(orderMapper.toOrderCreatedEvent(order));
            OutboxEvent outboxEvent = OutboxEvent.builder()
                    .aggregateType("ORDER")
                    .aggregateId(order.getId().toString())
                    .topic(orderPaymentRequestedTopic)
                    .eventKey(order.getId())
                    .eventType("ORDER_PAYMENT_REQUESTED")
                    .payload(payload)
                    .status(OutboxStatus.PENDING)
                    .build();
            outboxEventRepository.save(outboxEvent);
            log.info("Outbox event stored. aggregateId={}, topic={}", order.getId(), orderPaymentRequestedTopic);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize order event for outbox", ex);
        }
    }

    private String buildStatusMessage(OrderStatus status) {
        return switch (status) {
            case CREATED -> "Sipariş oluşturuldu.";
            case PAYMENT_PENDING -> "Ödeme bekleniyor.";
            case PAID -> "Ödeme başarıyla tamamlandı.";
            case PAYMENT_FAILED -> "Ödeme işlemi başarısız oldu.";
            case CANCELLED -> "Sipariş iptal edildi.";
        };
    }
}
