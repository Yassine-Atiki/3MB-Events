package com.mbevents._mb_events.dto.request.user;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileRequest {
    @Size(max = 100) private String firstName;
    @Size(max = 100) private String lastName;
    @Size(max = 50) private String phone;
    @Size(max = 255) private String organization;
    /** Data URL (base64) from FE — can be several MB; empty string clears avatar. */
    @Size(max = 7_000_000) private String avatarUrl;
}
