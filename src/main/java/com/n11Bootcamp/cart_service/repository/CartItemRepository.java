package com.n11Bootcamp.cart_service.repository;

import com.n11Bootcamp.cart_service.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CartItemRepository extends JpaRepository<CartItem, UUID> {
    Optional<CartItem> findByIdAndCartId(UUID id, UUID cartId);

    List<CartItem> findAllByCartIdAndProductId(UUID cartId, UUID productId);

    List<CartItem> findAllByCartIdAndQuantityGreaterThan(UUID cartId, Integer quantity);
}
