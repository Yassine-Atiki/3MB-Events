package com.mbevents._mb_events.dto.request.event;

import com.mbevents._mb_events.enums.EventVisibility;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
public class UpdateEventRequest {
    @Size(max = 255) private String title;
    @Size(max = 10000) private String description;
    @Size(max = 500) private String shortDescription;
    /** HTTPS URL or data URL (base64 upload from FE). */
    @Size(max = 7_000_000) private String coverImageUrl;
    private String categoryId;
    private String venueId;
    private Instant startAt;
    private Instant endAt;
    @Size(max = 100) private String city;
    @Positive private Integer capacity;
    private EventVisibility visibility;
    private Boolean isFree;
    @PositiveOrZero private BigDecimal priceFrom;
}
