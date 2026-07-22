package com.mbevents._mb_events.dto.request.refund;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RefundDecisionRequest {
    @Size(max = 4000)
    private String adminNote;
}
