package com.mbevents._mb_events.dto.response.auth;

import java.util.List;

public record TotpEnableResponse(List<String> recoveryCodes) {
}
