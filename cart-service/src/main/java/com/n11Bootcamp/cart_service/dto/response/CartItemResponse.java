package com.n11Bootcamp.cart_service.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class CartItemResponse {
    private UUID id;
    private UUID productId;
    private String productNameSnapshot;
    private BigDecimal productPriceSnapshot;
    private Integer quantity;
    private String imageUrl;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
