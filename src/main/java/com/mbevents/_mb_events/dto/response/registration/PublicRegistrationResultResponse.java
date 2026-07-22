package com.mbevents._mb_events.dto.response.registration;

import com.mbevents._mb_events.enums.RegistrationSource;
import com.mbevents._mb_events.enums.RegistrationStatus;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Public self-registration result. When {@code checkoutUrl} is set, the participant
 * must complete Stripe Checkout before the registration becomes CONFIRMED.
 */
@Builder
public record PublicRegistrationResultResponse(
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
        Instant checkedInAt,
        String checkoutUrl
) {
}
