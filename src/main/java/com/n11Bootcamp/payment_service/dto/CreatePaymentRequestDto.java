package com.n11Bootcamp.payment_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreatePaymentRequestDto {

    @NotBlank
    private String keycloakUserId;

    @NotNull
    private Integer installment;
}
