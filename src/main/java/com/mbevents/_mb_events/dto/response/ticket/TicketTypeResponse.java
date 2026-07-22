package com.mbevents._mb_events.dto.response.ticket;

import com.mbevents._mb_events.enums.TicketTypeKind;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;

@Builder
public record TicketTypeResponse(
        String id, String eventId, String name, TicketTypeKind kind, BigDecimal price,
        String currency, Integer quantityTotal, Integer quantitySold, Instant saleStartAt,
        Instant saleEndAt, Integer maxPerOrder, String description
) {
}
