package com.mbevents._mb_events.dto.response.admin;

import lombok.Builder;

@Builder
public record ImpersonateResponse(String accessToken) {
}
