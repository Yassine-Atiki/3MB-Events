package com.mbevents._mb_events.dto.response.payment;

import com.mbevents._mb_events.enums.PaymentIntentStatus;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;

@Builder
public record PaymentIntentResponse(
        String id, String registrationId, BigDecimal amount, String currency,
        PaymentIntentStatus status, String clientSecret, Instant createdAt
) {
}
