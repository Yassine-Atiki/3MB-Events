package com.mbevents._mb_events.dto.request.registration;

import com.mbevents._mb_events.enums.RegistrationStatus;
import lombok.Data;

@Data
public class RegistrationSearchParams {
    private Integer page;
    private Integer size;
    private String sort;
    private String eventId;
    private String participantEmail;
    private RegistrationStatus status;
}
