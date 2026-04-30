package com.n11Bootcamp.cart_service.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
public class AddCartItemRequest {

    @NotNull
    private UUID productId;

    @NotBlank
    private String productNameSnapshot;

    @NotNull
    @DecimalMin(value = "0.0", inclusive = false)
    private BigDecimal productPriceSnapshot;

    @NotNull
    @Min(1)
    private Integer quantity;
}
