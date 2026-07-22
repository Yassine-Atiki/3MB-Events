package com.mbevents._mb_events.dto.response.category;

import lombok.Builder;

@Builder
public record CategoryResponse(
        String id, String name, String slug, String icon, String description, Long eventCount
) {
}
