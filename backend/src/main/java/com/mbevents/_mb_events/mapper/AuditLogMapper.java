package com.mbevents._mb_events.mapper;

import com.mbevents._mb_events.dto.response.admin.AuditLogResponse;
import com.mbevents._mb_events.entity.AuditLogEntry;
import org.springframework.stereotype.Component;

@Component
public class AuditLogMapper {

    public AuditLogResponse toResponse(AuditLogEntry entry) {
        if (entry == null) {
            return null;
        }
        return AuditLogResponse.builder()
                .id(entry.getId().toString())
                .actorUserId(entry.getActor() == null ? null : entry.getActor().getId().toString())
                .actorName(entry.getActorName())
                .action(entry.getAction())
                .targetType(entry.getTargetType())
                .targetId(entry.getTargetId())
                .metadata(entry.getMetadata())
                .createdAt(entry.getCreatedAt())
                .build();
    }
}
