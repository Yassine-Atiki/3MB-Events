package com.mbevents._mb_events.dto.response.admin;

import lombok.Builder;

import java.time.Instant;
import java.util.Map;

@Builder
public record AuditLogResponse(
        String id, String actorUserId, String actorName, String action, String targetType,
        String targetId, Map<String, Object> metadata, Instant createdAt
) {
}
