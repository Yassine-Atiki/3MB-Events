package com.mbevents._mb_events.dto.response.common;

import lombok.Builder;

import java.time.Instant;
import java.util.Map;

@Builder
public record ApiErrorResponse(
        int status,
        String message,
        String code,
        Map<String, String> errors,
        Instant timestamp
) {
}
