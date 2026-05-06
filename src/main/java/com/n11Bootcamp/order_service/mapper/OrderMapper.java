package com.n11Bootcamp.order_service.mapper;

import com.n11Bootcamp.order_service.dto.OrderResponse;
import com.n11Bootcamp.order_service.entity.Order;
import com.n11Bootcamp.order_service.event.OrderCreatedEvent;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper {

    public OrderResponse toResponse(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getUserId(),
                order.getUserEmail(),
                order.getUserFullName(),
                order.getPhoneNumber(),
                order.getAddress(),
                order.getCartId(),
                order.getTotalPrice(),
                order.getStatus(),
                order.getCreatedAt()
        );
    }

    public OrderCreatedEvent toOrderCreatedEvent(Order order) {
        return new OrderCreatedEvent(
                order.getId(),
                order.getUserId(),
                order.getCartId(),
                order.getTotalPrice(),
                order.getUserEmail(),
                order.getUserFullName(),
                order.getAddress(),
                order.getPhoneNumber(),
                order.getCreatedAt(),
                order.getStatus().name()
        );
    }

}
