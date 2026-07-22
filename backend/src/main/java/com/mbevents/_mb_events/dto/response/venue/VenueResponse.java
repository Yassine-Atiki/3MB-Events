package com.mbevents._mb_events.dto.response.venue;

import lombok.Builder;

@Builder
public record VenueResponse(
        String id, String name, String address, String city, String postalCode, String country,
        Double latitude, Double longitude, Integer capacity, String description
) {
}
