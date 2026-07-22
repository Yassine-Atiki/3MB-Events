package com.mbevents._mb_events.dto.response.auth;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mbevents._mb_events.dto.response.user.UserResponse;
import lombok.Builder;

/**
 * Unified login/Google response: either a full session or a 2FA challenge.
 * Single concrete type so Jackson always serializes the active fields.
 */
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AuthFlowResponse(
        Boolean requires2fa,
        String preAuthToken,
        UserResponse user,
        String accessToken,
        String refreshToken
) {

    public static AuthFlowResponse challenge(String preAuthToken) {
        return AuthFlowResponse.builder()
                .requires2fa(true)
                .preAuthToken(preAuthToken)
                .build();
    }

    public static AuthFlowResponse session(AuthResponse auth) {
        return AuthFlowResponse.builder()
                .requires2fa(false)
                .user(auth.user())
                .accessToken(auth.accessToken())
                .refreshToken(auth.refreshToken())
                .build();
    }
}
