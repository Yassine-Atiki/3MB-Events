package com.mbevents._mb_events.dto.response.ticket;

import lombok.Builder;

@Builder
public record EventScanStatsResponse(
        String eventId,
        long scanned,
        long issued,
        int capacity
) {
}
