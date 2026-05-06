package com.n11Bootcamp.payment_service.messaging;

import com.n11Bootcamp.payment_service.event.OrderCreatedEvent;
import com.n11Bootcamp.payment_service.event.PaymentFailedEvent;
import com.n11Bootcamp.payment_service.event.PaymentSucceededEvent;
import com.n11Bootcamp.payment_service.outbox.OutboxEventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentOutboxPublisher {

    private final OutboxEventService outboxEventService;

    @Value("${app.kafka.topics.payment-succeeded}")
    private String paymentSucceededTopic;

    @Value("${app.kafka.topics.payment-failed}")
    private String paymentFailedTopic;

    public void publishSucceeded(OrderCreatedEvent sourceEvent, PaymentSucceededEvent event) {
        String orderId = sourceEvent.orderId().toString();
        log.info("Queueing payment succeeded outbox event for topic={} orderId={}, paymentId={}",
                paymentSucceededTopic, sourceEvent.orderId(), event.paymentId());
        outboxEventService.addEvent("PAYMENT", orderId, paymentSucceededTopic, event);
        log.info("Payment succeeded outbox event queued for orderId={}", sourceEvent.orderId());
    }

    public void publishFailed(OrderCreatedEvent sourceEvent, PaymentFailedEvent event) {
        String orderId = sourceEvent.orderId().toString();
        log.info("Queueing payment failed outbox event for topic={} orderId={}, reason={}",
                paymentFailedTopic, sourceEvent.orderId(), event.reason());
        outboxEventService.addEvent("PAYMENT", orderId, paymentFailedTopic, event);
        log.warn("Payment failed outbox event queued for orderId={}, reason={}", sourceEvent.orderId(), event.reason());
    }
}
