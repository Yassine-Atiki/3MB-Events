package com.mbevents._mb_events.dto.request.registration;

import com.mbevents._mb_events.enums.RegistrationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ChangeRegistrationStatusRequest {
    @NotNull
    private RegistrationStatus status;
}
