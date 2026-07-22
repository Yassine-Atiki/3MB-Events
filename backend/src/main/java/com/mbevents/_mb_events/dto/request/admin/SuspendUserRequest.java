package com.mbevents._mb_events.dto.request.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SuspendUserRequest {
    @NotBlank @Size(max = 1000)
    private String reason;
}
