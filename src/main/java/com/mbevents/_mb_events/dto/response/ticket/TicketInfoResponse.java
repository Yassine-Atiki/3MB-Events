package com.mbevents._mb_events.dto.response.ticket;

import com.mbevents._mb_events.enums.TicketStatus;
import lombok.Builder;

import java.time.Instant;

@Builder
public record TicketInfoResponse(
        /** PARTICIPANT_VIEW (read-only) or ORGANIZER_VIEW (read-only preview; validate separately). */
        String mode,
        String eventId,
        String eventTitle,
        String city,
        String ticketId,
        String participantFirstName,
        String participantLastName,
        String participantEmail,
        String ticketTypeName,
        TicketStatus status,
        Instant issuedAt,
        Instant usedAt,
        Instant eventStartAt,
        Instant eventEndAt,
        /** True when the caller may call POST /validate for this event. */
        boolean canValidate,
        String message
) {
}
