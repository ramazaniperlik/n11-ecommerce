package com.n11Bootcamp.payment_service.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.n11Bootcamp.payment_service.event.OrderCreatedEvent;
import com.n11Bootcamp.payment_service.event.PaymentFailedEvent;
import com.n11Bootcamp.payment_service.event.PaymentSucceededEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxEventDispatcher {

    private final OutboxEventService outboxEventService;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${app.kafka.topics.order-created}")
    private String orderCreatedTopic;

    @Value("${app.kafka.topics.payment-succeeded}")
    private String paymentSucceededTopic;

    @Value("${app.kafka.topics.payment-failed}")
    private String paymentFailedTopic;

    @Scheduled(fixedDelayString = "${app.outbox.dispatch-delay-ms:1000}")
    public void dispatchPendingEvents() {
        List<String> allowedTopics = List.of(paymentSucceededTopic, paymentFailedTopic);
        outboxEventService.findPendingByTopics(allowedTopics).forEach(event -> {
            try {
                Object payloadObject = resolvePayload(event.getTopic(), event.getPayload());
                kafkaTemplate.send(event.getTopic(), event.getAggregateId(), payloadObject);
                outboxEventService.markPublished(event);
                log.info("Outbox event published: id={}, topic={}, aggregateId={}",
                        event.getId(), event.getTopic(), event.getAggregateId());
            } catch (Exception ex) {
                outboxEventService.markFailed(event);
                log.error("Outbox publish failed: id={}, topic={}, reason={}",
                        event.getId(), event.getTopic(), ex.getMessage(), ex);
            }
        });
    }

    private Object resolvePayload(String topic, String payload) throws Exception {
        if (topic.equals(orderCreatedTopic)) {
            return objectMapper.readValue(payload, OrderCreatedEvent.class);
        }
        if (topic.equals(paymentSucceededTopic)) {
            return objectMapper.readValue(payload, PaymentSucceededEvent.class);
        }
        if (topic.equals(paymentFailedTopic)) {
            return objectMapper.readValue(payload, PaymentFailedEvent.class);
        }
        return objectMapper.readValue(payload, Object.class);
    }
}
