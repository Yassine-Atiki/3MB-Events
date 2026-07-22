package com.mbevents._mb_events.dto.response.ticket;

import lombok.Builder;

@Builder
public record TicketEmailSendResponse(
        int sent,
        int skipped,
        String message
) {
}
