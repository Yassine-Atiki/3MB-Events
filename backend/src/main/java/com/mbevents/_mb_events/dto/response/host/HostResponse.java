package com.mbevents._mb_events.dto.response.host;

import com.mbevents._mb_events.enums.UserStatus;
import lombok.Builder;

import java.time.Instant;
import java.util.List;

@Builder
public record HostResponse(
        String id,
        String email,
        String firstName,
        String lastName,
        UserStatus status,
        boolean invitationPending,
        List<String> assignedEventIds,
        Instant createdAt
) {
}
