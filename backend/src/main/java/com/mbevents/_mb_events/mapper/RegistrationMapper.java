package com.mbevents._mb_events.mapper;

import com.mbevents._mb_events.dto.response.registration.RegistrationResponse;
import com.mbevents._mb_events.entity.Registration;
import org.springframework.stereotype.Component;

@Component
public class RegistrationMapper {

    public RegistrationResponse toResponse(Registration registration) {
        if (registration == null) {
            return null;
        }
        return RegistrationResponse.builder()
                .id(registration.getId().toString())
                .eventId(registration.getEvent().getId().toString())
                .ticketTypeId(registration.getTicketType().getId().toString())
                .status(registration.getStatus())
                .source(registration.getSource())
                .quantity(registration.getQuantity())
                .totalPrice(registration.getTotalPrice())
                .currency(registration.getCurrency())
                .participantFirstName(registration.getParticipantFirstName())
                .participantLastName(registration.getParticipantLastName())
                .participantEmail(registration.getParticipantEmail())
                .participantPhone(registration.getParticipantPhone())
                .createdAt(registration.getCreatedAt())
                .updatedAt(registration.getUpdatedAt())
                .checkedInAt(registration.getCheckedInAt())
                .build();
    }
}
