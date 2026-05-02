package com.n11Bootcamp.order_service.repository;

import com.n11Bootcamp.order_service.entity.Order;
import com.n11Bootcamp.order_service.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findFirstByUserIdAndCartIdAndStatus(UUID userId, UUID cartId, OrderStatus status);
}
