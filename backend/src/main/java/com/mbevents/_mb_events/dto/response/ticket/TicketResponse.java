package com.mbevents._mb_events.dto.response.ticket;

import com.mbevents._mb_events.enums.TicketStatus;
import lombok.Builder;

import java.time.Instant;

@Builder
public record TicketResponse(
        String id,
        String ticketTypeId,
        String registrationId,
        String eventId,
        String accessToken,
        String participantFirstName,
        String participantLastName,
        String participantEmail,
        TicketStatus status,
        String qrCode,
        /** Deep-link for QR images: opens participant read-only view. */
        String publicQrUrl,
        String seatLabel,
        Instant issuedAt,
        Instant usedAt
) {
}
