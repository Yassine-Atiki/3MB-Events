package com.mbevents._mb_events.dto.request.event;

import com.mbevents._mb_events.enums.EventStatus;
import lombok.Data;

import java.time.Instant;

@Data
public class EventSearchParams {
    private Integer page;
    private Integer size;
    private String sort;
    private String query;
    private String categoryId;
    private String city;
    private EventStatus status;
    private String organizerId;
    private Instant from;
    private Instant to;
    private Boolean isFree;
}
