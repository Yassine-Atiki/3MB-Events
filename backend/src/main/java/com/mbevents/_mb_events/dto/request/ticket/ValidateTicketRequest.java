package com.mbevents._mb_events.dto.request.ticket;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ValidateTicketRequest {
    @NotBlank
    private String qrCode;

    /** Event currently being scanned — ticket must belong to this event. */
    @NotBlank
    private String eventId;
}
