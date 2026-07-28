package com.mbevents._mb_events.dto.response.registration;

import com.mbevents._mb_events.dto.response.ticket.TicketTypeResponse;
import lombok.Builder;

import java.time.Instant;
import java.util.List;

@Builder
public record PublicRegistrationInfoResponse(
        String eventId,
        String eventTitle,
        String eventSlug,
        String shortDescription,
        String coverImageUrl,
        Instant startAt,
        Instant endAt,
        String city,
        boolean isFree,
        List<TicketTypeResponse> ticketTypes
) {
}
