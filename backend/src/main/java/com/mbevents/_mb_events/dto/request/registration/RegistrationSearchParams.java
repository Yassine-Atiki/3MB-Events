package com.mbevents._mb_events.dto.request.registration;

import com.mbevents._mb_events.enums.RegistrationStatus;
import lombok.Data;

@Data
public class RegistrationSearchParams {
    private Integer page;
    private Integer size;
    private String sort;
    private String eventId;
    /** Exact email match (legacy). Prefer {@link #query} for UI search. */
    private String participantEmail;
    /** Case-insensitive search on first name, last name, full name, or email. */
    private String query;
    private RegistrationStatus status;
}
