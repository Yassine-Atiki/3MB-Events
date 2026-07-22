package com.mbevents._mb_events.dto.request.auth;

import com.mbevents._mb_events.enums.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class GoogleAuthRequest {

    @NotBlank
    private String idToken;

    /** Defaults to ORGANIZER when omitted. ADMIN is rejected. */
    private UserRole role;

    @Size(max = 255)
    private String organization;
}
