package com.mbevents._mb_events.dto.response.auth;

import com.mbevents._mb_events.dto.response.user.UserResponse;
import lombok.Builder;

@Builder
public record AuthResponse(UserResponse user, String accessToken, String refreshToken) {
}
