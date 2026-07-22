package com.mbevents._mb_events.dto.request.event;

import com.mbevents._mb_events.enums.EventStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ChangeEventStatusRequest {
    @NotNull
    private EventStatus status;
}
