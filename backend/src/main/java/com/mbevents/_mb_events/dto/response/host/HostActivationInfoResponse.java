package com.mbevents._mb_events.dto.response.host;

import lombok.Builder;

@Builder
public record HostActivationInfoResponse(
        String email,
        String firstName,
        String lastName,
        String organizationName
) {
}
