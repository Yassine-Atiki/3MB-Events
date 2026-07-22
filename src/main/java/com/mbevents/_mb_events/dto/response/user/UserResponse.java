package com.mbevents._mb_events.dto.response.user;

import com.mbevents._mb_events.enums.UserRole;
import com.mbevents._mb_events.enums.UserStatus;
import lombok.Builder;

import java.time.Instant;

@Builder
public record UserResponse(
        String id, String email, String firstName, String lastName, UserRole role,
        UserStatus status, String organization, String organizationId, String phone, String avatarUrl,
        Instant createdAt, Instant lastLoginAt, boolean totpEnabled
) {
}
