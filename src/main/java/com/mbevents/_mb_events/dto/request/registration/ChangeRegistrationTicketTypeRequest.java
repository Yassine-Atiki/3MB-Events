package com.mbevents._mb_events.dto.request.registration;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChangeRegistrationTicketTypeRequest {
    @NotBlank
    private String ticketTypeId;
}
