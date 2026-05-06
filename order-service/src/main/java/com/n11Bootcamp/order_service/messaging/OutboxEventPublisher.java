package com.n11Bootcamp.order_service.messaging;

import com.n11Bootcamp.order_service.entity.OutboxEvent;
import com.n11Bootcamp.order_service.entity.OutboxStatus;
import com.n11Bootcamp.order_service.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
public class OutboxEventPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Scheduled(fixedDelayString = "${app.kafka.outbox.publish-fixed-delay-ms:3000}")
    public void publishPendingEvents() {
        try {
            List<OutboxEvent> pendingEvents = outboxEventRepository.findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);

            for (OutboxEvent outboxEvent : pendingEvents) {
                publishSingleEvent(outboxEvent);
            }
        } catch (Exception ex) {
            log.error("Unexpected error in outbox scheduler loop", ex);
        }
    }

    private void publishSingleEvent(OutboxEvent outboxEvent) {
        try {
            kafkaTemplate.send(outboxEvent.getTopic(), outboxEvent.getEventKey().toString(), outboxEvent.getPayload()).get();
            outboxEvent.setStatus(OutboxStatus.SENT);
            outboxEvent.setPublishedAt(LocalDateTime.now());
            outboxEvent.setErrorMessage(null);
            outboxEventRepository.save(outboxEvent);
            log.info("Outbox event published. outboxEventId={}, topic={}, aggregateId={}",
                    outboxEvent.getId(), outboxEvent.getTopic(), outboxEvent.getAggregateId());
        } catch (Exception ex) {
            outboxEvent.setStatus(OutboxStatus.FAILED);
            outboxEvent.setRetryCount((outboxEvent.getRetryCount() == null ? 0 : outboxEvent.getRetryCount()) + 1);
            outboxEvent.setErrorMessage(ex.getMessage());
            outboxEventRepository.save(outboxEvent);
            log.error("Outbox event publish failed. outboxEventId={}, topic={}, error={}",
                    outboxEvent.getId(), outboxEvent.getTopic(), ex.getMessage(), ex);
        }
    }
}
