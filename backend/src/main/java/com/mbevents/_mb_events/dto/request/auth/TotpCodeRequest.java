package com.mbevents._mb_events.dto.request.auth;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TotpCodeRequest {
    @NotBlank
    private String code;
}
