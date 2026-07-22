package com.mbevents._mb_events.mapper;

import com.mbevents._mb_events.config.AppProperties;
import com.mbevents._mb_events.dto.response.ticket.TicketResponse;
import com.mbevents._mb_events.entity.Registration;
import com.mbevents._mb_events.entity.Ticket;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class TicketMapper {

    private final AppProperties appProperties;

    public TicketResponse toResponse(Ticket ticket) {
        if (ticket == null) {
            return null;
        }
        Registration registration = ticket.getRegistration();
        return TicketResponse.builder()
                .id(ticket.getId().toString())
                .ticketTypeId(ticket.getTicketType().getId().toString())
                .registrationId(registration.getId().toString())
                .eventId(ticket.getEvent().getId().toString())
                .accessToken(ticket.getAccessToken())
                .participantFirstName(registration.getParticipantFirstName())
                .participantLastName(registration.getParticipantLastName())
                .participantEmail(registration.getParticipantEmail())
                .status(ticket.getStatus())
                .qrCode(ticket.getQrCode())
                .publicQrUrl(buildPublicTicketUrl(ticket))
                .seatLabel(ticket.getSeatLabel())
                .issuedAt(ticket.getIssuedAt())
                .usedAt(ticket.getUsedAt())
                .build();
    }

    private String buildPublicTicketUrl(Ticket ticket) {
        String base = appProperties.getFrontendUrl();
        if (!StringUtils.hasText(base)) {
            base = "http://localhost:4200";
        }
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/billet?qr=" + ticket.getQrCode()
                + "&eventId=" + ticket.getEvent().getId();
    }
}
