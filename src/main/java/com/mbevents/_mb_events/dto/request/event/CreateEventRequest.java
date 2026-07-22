package com.mbevents._mb_events.dto.request.event;

import com.mbevents._mb_events.enums.EventStatus;
import com.mbevents._mb_events.enums.EventVisibility;
import com.mbevents._mb_events.validation.EventDateRange;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@EventDateRange
public class CreateEventRequest {
    @NotBlank @Size(max = 255) private String title;
    @NotBlank @Size(max = 10000) private String description;
    @NotBlank @Size(max = 500) private String shortDescription;
    /** HTTPS URL or data URL (base64 upload from FE). */
    @Size(max = 7_000_000) private String coverImageUrl;
    @NotBlank private String categoryId;
    @NotBlank private String venueId;
    @NotNull private Instant startAt;
    @NotNull private Instant endAt;
    @NotBlank @Size(max = 100) private String city;
    @NotNull @Positive private Integer capacity;
    @NotNull private EventVisibility visibility;
    @NotNull private Boolean isFree;
    @PositiveOrZero private BigDecimal priceFrom;
    /** Optional initial status. Only BROUILLON or PUBLIE are accepted; defaults to BROUILLON. */
    private EventStatus status;
}
