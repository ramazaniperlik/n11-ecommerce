package com.n11Bootcamp.payment_service.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxEventService {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;

    @Transactional
    public void addEvent(String aggregateType, String aggregateId, String topic, Object event) {
        String payload;
        try {
            payload = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize outbox event", e);
        }

        OutboxEvent outboxEvent = OutboxEvent.builder()
                .aggregateType(aggregateType)
                .aggregateId(aggregateId)
                .topic(topic)
                .eventKey(UUID.randomUUID())
                .eventType(event != null ? event.getClass().getSimpleName() : "UnknownEvent")
                .payload(payload)
                .status(OutboxStatus.PENDING)
                .retryCount(0)
                .createdAt(LocalDateTime.now())
                .build();

        try {
            outboxEventRepository.save(outboxEvent);
            log.info("Outbox event persisted: aggregateType={}, aggregateId={}, topic={}, eventType={}, eventKey={}",
                    aggregateType, aggregateId, topic, outboxEvent.getEventType(), outboxEvent.getEventKey());
        } catch (DataAccessException ex) {
            log.error("Outbox JPA persist failed, fallback SQL insert will be attempted: aggregateType={}, aggregateId={}, topic={}, reason={}",
                    aggregateType, aggregateId, topic, ex.getMessage());
            fallbackInsert(outboxEvent, ex);
        }
    }

    private void fallbackInsert(OutboxEvent event, DataAccessException originalEx) {
        try {
            String sql = """
                    INSERT INTO outbox_events
                    (id, aggregate_type, aggregate_id, topic, event_key, event_type, payload, status, retry_count, created_at, published_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """;

            jdbcTemplate.update(
                    sql,
                    event.getId() != null ? event.getId() : UUID.randomUUID(),
                    event.getAggregateType(),
                    event.getAggregateId(),
                    event.getTopic(),
                    event.getEventKey() != null ? event.getEventKey() : UUID.randomUUID(),
                    event.getEventType(),
                    event.getPayload(),
                    event.getStatus() != null ? event.getStatus().name() : OutboxStatus.PENDING.name(),
                    event.getRetryCount() != null ? event.getRetryCount() : 0,
                    event.getCreatedAt() != null ? event.getCreatedAt() : LocalDateTime.now(),
                    event.getPublishedAt()
            );

            log.info("Outbox fallback SQL insert succeeded: aggregateId={}, topic={}, eventKey={}",
                    event.getAggregateId(), event.getTopic(), event.getEventKey());
        } catch (Exception fallbackEx) {
            log.error("Outbox fallback SQL insert failed: aggregateId={}, topic={}, originalReason={}, fallbackReason={}",
                    event.getAggregateId(), event.getTopic(), originalEx.getMessage(), fallbackEx.getMessage(), fallbackEx);
            throw originalEx;
        }
    }

    public List<OutboxEvent> findPending() {
        return outboxEventRepository.findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);
    }

    public List<OutboxEvent> findPendingByTopics(List<String> topics) {
        return outboxEventRepository.findTop100ByStatusAndTopicInOrderByCreatedAtAsc(OutboxStatus.PENDING, topics);
    }

    @Transactional
    public void markPublished(OutboxEvent event) {
        event.setStatus(OutboxStatus.SENT);
        event.setPublishedAt(LocalDateTime.now());
        outboxEventRepository.save(event);
    }

    @Transactional
    public void markFailed(OutboxEvent event) {
        event.setStatus(OutboxStatus.FAILED);
        int retryCount = event.getRetryCount() == null ? 0 : event.getRetryCount();
        event.setRetryCount(retryCount + 1);
        outboxEventRepository.save(event);
    }
}
