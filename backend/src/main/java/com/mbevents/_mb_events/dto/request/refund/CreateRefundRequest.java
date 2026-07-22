package com.mbevents._mb_events.dto.request.refund;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateRefundRequest {
    @NotBlank private String registrationId;
    @NotBlank @Size(max = 4000) private String reason;
}
