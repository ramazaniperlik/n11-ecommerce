package com.n11Bootcamp.cart_service.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PatchCartItemQuantityRequest {

    public enum Operation {
        INCREASE,
        DECREASE
    }

    @NotNull
    private Operation operation;

    @NotNull
    @Min(1)
    private Integer amount;
}
