package com.mbevents._mb_events.mapper;

import com.mbevents._mb_events.dto.response.ticket.TicketTypeResponse;
import com.mbevents._mb_events.entity.TicketType;
import org.springframework.stereotype.Component;

@Component
public class TicketTypeMapper {

    public TicketTypeResponse toResponse(TicketType ticketType) {
        if (ticketType == null) {
            return null;
        }
        return TicketTypeResponse.builder()
                .id(ticketType.getId().toString())
                .eventId(ticketType.getEvent().getId().toString())
                .name(ticketType.getName())
                .kind(ticketType.getKind())
                .price(ticketType.getPrice())
                .currency(ticketType.getCurrency())
                .quantityTotal(ticketType.getQuantityTotal())
                .quantitySold(ticketType.getQuantitySold())
                .saleStartAt(ticketType.getSaleStartAt())
                .saleEndAt(ticketType.getSaleEndAt())
                .maxPerOrder(ticketType.getMaxPerOrder())
                .description(ticketType.getDescription())
                .build();
    }
}
