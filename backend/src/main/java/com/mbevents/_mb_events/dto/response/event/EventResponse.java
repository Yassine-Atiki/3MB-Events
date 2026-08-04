package com.mbevents._mb_events.dto.response.event;

import com.mbevents._mb_events.enums.EventStatus;
import com.mbevents._mb_events.enums.EventVisibility;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;

@Builder(toBuilder = true)
public record EventResponse(
        String id, String slug, String title, String description, String shortDescription,
        String coverImageUrl, EventStatus status, String categoryId, String venueId,
        String organizerId, String organizerName, Instant startAt, Instant endAt, String city,
        Integer capacity, EventVisibility visibility, BigDecimal priceFrom, boolean isFree,
        boolean publicRegistrationEnabled, String publicRegistrationToken,
        Instant createdAt, Instant updatedAt,
        /** Door metrics for host mobile (null on standard organizer/admin payloads). */
        Long scanned,
        Long quantitySold,
        Double occupancyRate
) {
}
