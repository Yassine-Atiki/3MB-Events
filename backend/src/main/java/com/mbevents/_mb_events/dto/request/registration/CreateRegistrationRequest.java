package com.mbevents._mb_events.dto.request.registration;

import com.mbevents._mb_events.enums.RegistrationSource;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateRegistrationRequest {
    @NotBlank private String eventId;
    @NotBlank private String ticketTypeId;

    /** Always 1 — one participant = one registration. Optional for API compatibility. */
    @Min(1) @Max(1)
    private Integer quantity = 1;

    /** MANUAL (default) or IMPORT — never PUBLIC via this endpoint. */
    private RegistrationSource source = RegistrationSource.MANUAL;

    @NotBlank @Size(max = 100)
    private String participantFirstName;

    @NotBlank @Size(max = 100)
    private String participantLastName;

    @NotBlank @Email @Size(max = 255)
    private String participantEmail;

    @Size(max = 40)
    private String participantPhone;
}
