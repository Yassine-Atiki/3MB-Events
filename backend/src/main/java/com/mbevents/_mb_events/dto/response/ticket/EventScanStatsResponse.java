package com.mbevents._mb_events.dto.response.ticket;

import lombok.Builder;

@Builder
public record EventScanStatsResponse(
        String eventId,
        long scanned,
        /** Places vendues — aligned with organizer web occupancy (sum of ticket-type quantitySold). */
        long issued,
        int capacity,
        /** Alias of {@code issued} for mobile clients. */
        long registeredQuantity,
        /** Number of ticket rows issued for the event. */
        long registeredCount,
        /** Occupied / capacity in range 0–1 (e.g. 0.06 = 6%). */
        double occupancyRate
) {
}
