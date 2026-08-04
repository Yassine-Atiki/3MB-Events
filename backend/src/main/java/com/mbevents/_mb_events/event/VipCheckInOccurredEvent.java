package com.mbevents._mb_events.event;

import com.mbevents._mb_events.enums.TicketTypeKind;

import java.time.Instant;
import java.util.UUID;

/**
 * Published after a successful VIP/VVIP door scan (after the DB commit).
 */
public record VipCheckInOccurredEvent(
        UUID organizerId,
        UUID eventId,
        String eventTitle,
        String participantFirstName,
        String participantLastName,
        String ticketTypeName,
        TicketTypeKind kind,
        Instant checkedInAt
) {
}
