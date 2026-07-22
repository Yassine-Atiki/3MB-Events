package com.mbevents._mb_events.dto.request.payment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreatePaymentIntentRequest {
    @NotBlank private String registrationId;
    @NotNull @Positive private BigDecimal amount;
    @NotBlank @Size(min = 3, max = 3) private String currency;
}
