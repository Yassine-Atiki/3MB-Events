package com.mbevents._mb_events.util;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Normalizes raw scanner output: either an opaque {@code TKT-…} payload
 * or a public ticket URL containing {@code ?qr=} / {@code &qr=}.
 */
@Component
public class QrCodePayloadParser {

    public String extractQrCode(String raw) {
        if (!StringUtils.hasText(raw)) {
            return raw;
        }
        String trimmed = raw.trim();
        if (!looksLikeUrl(trimmed)) {
            return trimmed;
        }
        try {
            String qr = UriComponentsBuilder.fromUriString(trimmed).build().getQueryParams().getFirst("qr");
            if (StringUtils.hasText(qr)) {
                return qr.trim();
            }
        } catch (Exception ignored) {
            // fall through
        }
        return trimmed;
    }

    private boolean looksLikeUrl(String value) {
        String lower = value.toLowerCase();
        return lower.startsWith("http://") || lower.startsWith("https://");
    }
}
