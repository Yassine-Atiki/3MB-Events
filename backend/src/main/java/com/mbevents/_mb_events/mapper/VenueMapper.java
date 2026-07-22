package com.mbevents._mb_events.mapper;

import com.mbevents._mb_events.dto.response.venue.VenueResponse;
import com.mbevents._mb_events.entity.Venue;
import org.springframework.stereotype.Component;

@Component
public class VenueMapper {

    public VenueResponse toResponse(Venue venue) {
        if (venue == null) {
            return null;
        }
        return VenueResponse.builder()
                .id(venue.getId().toString())
                .name(venue.getName())
                .address(venue.getAddress())
                .city(venue.getCity())
                .postalCode(venue.getPostalCode())
                .country(venue.getCountry())
                .latitude(venue.getLatitude())
                .longitude(venue.getLongitude())
                .capacity(venue.getCapacity())
                .description(venue.getDescription())
                .build();
    }
}
