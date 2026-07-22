package com.mbevents._mb_events.mapper;

import com.mbevents._mb_events.dto.response.event.EventResponse;
import com.mbevents._mb_events.entity.Event;
import com.mbevents._mb_events.entity.User;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class EventMapper {

    public EventResponse toResponse(Event event) {
        if (event == null) {
            return null;
        }
        User organizer = event.getOrganizer();
        return EventResponse.builder()
                .id(event.getId().toString())
                .slug(event.getSlug())
                .title(event.getTitle())
                .description(event.getDescription())
                .shortDescription(event.getShortDescription())
                .coverImageUrl(event.getCoverImageUrl())
                .status(event.getStatus())
                .categoryId(event.getCategory() == null ? null : event.getCategory().getId().toString())
                .venueId(event.getVenue() == null ? null : event.getVenue().getId().toString())
                .organizerId(organizer == null ? null : organizer.getId().toString())
                .organizerName(organizer == null ? null : organizerName(organizer))
                .startAt(event.getStartAt())
                .endAt(event.getEndAt())
                .city(event.getCity())
                .capacity(event.getCapacity())
                .visibility(event.getVisibility())
                .priceFrom(event.getPriceFrom())
                .isFree(event.isFree())
                .publicRegistrationEnabled(event.isPublicRegistrationEnabled())
                .publicRegistrationToken(event.getPublicRegistrationToken())
                .createdAt(event.getCreatedAt())
                .updatedAt(event.getUpdatedAt())
                .build();
    }

    private String organizerName(User organizer) {
        if (organizer.getOrganizationEntity() != null
                && StringUtils.hasText(organizer.getOrganizationEntity().getName())) {
            return organizer.getOrganizationEntity().getName();
        }
        if (StringUtils.hasText(organizer.getOrganization())) {
            return organizer.getOrganization();
        }
        String first = organizer.getFirstName() == null ? "" : organizer.getFirstName();
        String last = organizer.getLastName() == null ? "" : organizer.getLastName();
        return (first + " " + last).trim();
    }
}
