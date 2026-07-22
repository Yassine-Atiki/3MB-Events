package com.mbevents._mb_events.dto.response.auth;

public record TotpSetupResponse(String secret, String otpauthUrl, String qrCodeDataUrl) {
}
