package com.n11Bootcamp.order_service.messaging;

import com.n11Bootcamp.order_service.event.PaymentFailedEvent;
import com.n11Bootcamp.order_service.event.PaymentSucceededEvent;
import com.n11Bootcamp.order_service.entity.OrderStatus;
import com.n11Bootcamp.order_service.repository.OrderRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@Slf4j
@RequiredArgsConstructor
public class PaymentResultConsumer {

    private final ObjectMapper objectMapper;
    private final OrderRepository orderRepository;

    @KafkaListener(topics = "${app.kafka.topics.payment-failed}", groupId = "${spring.kafka.consumer.group-id}")
    @Transactional
    public void onPaymentFailed(String payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            UUID orderId = extractOrderId(root);
            String reason = extractText(root, "reason", "failureReason", "message");

            if (orderId == null) {
                log.error("payment.failed event does not contain a valid orderId. payload={}", payload);
                return;
            }

            orderRepository.findById(orderId).ifPresentOrElse(order -> {
                if (order.getStatus() == OrderStatus.PAYMENT_PENDING) {
                    order.setStatus(OrderStatus.PAYMENT_FAILED);
                    orderRepository.save(order);
                    log.warn("Payment failed received. Order marked PAYMENT_FAILED. orderId={}, reason={}",
                            orderId, reason);
                } else {
                    order.setStatus(OrderStatus.CANCELLED);
                    orderRepository.save(order);
                    log.warn("Payment failed received in unexpected state. Order marked CANCELLED. orderId={}, previousStatus={}",
                            orderId, order.getStatus());
                }
            }, () -> log.warn("Payment failed received but order not found. orderId={}", orderId));

        } catch (JsonProcessingException ex) {
            log.error("Failed to deserialize payment.failed event payload={}", payload, ex);
        }
    }

    @KafkaListener(topics = "${app.kafka.topics.payment-succeeded}", groupId = "${spring.kafka.consumer.group-id}")
    public void onPaymentSucceeded(String payload) {
        try {
            PaymentSucceededEvent event = objectMapper.readValue(payload, PaymentSucceededEvent.class);

            orderRepository.findById(event.orderId()).ifPresentOrElse(order -> {
                if (order.getStatus() == OrderStatus.PAYMENT_PENDING) {
                    order.setStatus(OrderStatus.PAID);
                    orderRepository.save(order);
                    log.info("Payment succeeded received. Order marked PAID. orderId={}, transactionId={}",
                            event.orderId(), event.transactionId());
                } else {
                    order.setStatus(OrderStatus.CANCELLED);
                    orderRepository.save(order);
                    log.warn("Payment succeeded received in unexpected state. Order marked CANCELLED. orderId={}, previousStatus={}",
                            event.orderId(), order.getStatus());
                }
            }, () -> log.warn("Payment succeeded received but order not found. orderId={}", event.orderId()));
        } catch (JsonProcessingException ex) {
            log.error("Failed to deserialize payment.succeeded event payload={}", payload, ex);
        }
    }

    private UUID extractOrderId(JsonNode root) {
        String value = extractText(root, "orderId", "order_id", "orderID", "order-id");
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private String extractText(JsonNode root, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode node = root.get(fieldName);
            if (node != null && !node.isNull()) {
                String value = node.asText();
                if (value != null && !value.isBlank()) {
                    return value;
                }
            }
        }
        return null;
    }
}
