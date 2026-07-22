package com.mbevents._mb_events.dto.response.registration;

import com.mbevents._mb_events.enums.RegistrationSource;
import com.mbevents._mb_events.enums.RegistrationStatus;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;

@Builder
public record RegistrationResponse(
        String id,
        String eventId,
        String ticketTypeId,
        RegistrationStatus status,
        RegistrationSource source,
        Integer quantity,
        BigDecimal totalPrice,
        String currency,
        String participantFirstName,
        String participantLastName,
        String participantEmail,
        String participantPhone,
        Instant createdAt,
        Instant updatedAt,
        Instant checkedInAt
) {
}
