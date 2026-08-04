package com.mbevents._mb_events.dto.response.realtime;

import com.mbevents._mb_events.enums.TicketTypeKind;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload pushed over STOMP when a VIP/VVIP ticket is scanned at the door.
 */
public record VipCheckInNotification(
        UUID eventId,
        String eventTitle,
        String participantFirstName,
        String participantLastName,
        String ticketTypeName,
        TicketTypeKind kind,
        Instant checkedInAt
) {
}
