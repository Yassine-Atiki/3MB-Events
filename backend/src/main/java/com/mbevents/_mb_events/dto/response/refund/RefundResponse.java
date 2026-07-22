package com.mbevents._mb_events.dto.response.refund;

import com.mbevents._mb_events.enums.RefundStatus;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;

@Builder
public record RefundResponse(
        String id,
        String registrationId,
        String eventId,
        BigDecimal amount,
        String currency,
        String reason,
        RefundStatus status,
        Instant requestedAt,
        Instant processedAt,
        String adminNote,
        String participantFirstName,
        String participantLastName,
        String participantEmail
) {
}
