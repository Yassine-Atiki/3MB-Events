package com.mbevents._mb_events.dto.request.admin;

import lombok.Data;

import java.time.Instant;

@Data
public class AuditLogSearchParams {
    private Integer page;
    private Integer size;
    private String sort;
    private String actorUserId;
    private String targetType;
    private Instant from;
    private Instant to;
}
