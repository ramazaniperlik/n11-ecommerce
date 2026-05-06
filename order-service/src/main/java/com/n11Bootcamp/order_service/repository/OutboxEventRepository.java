package com.n11Bootcamp.order_service.repository;

import com.n11Bootcamp.order_service.entity.OutboxEvent;
import com.n11Bootcamp.order_service.entity.OutboxStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {
    List<OutboxEvent> findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus status);
}
