package com.mbevents._mb_events.dto.request.host;

import com.mbevents._mb_events.enums.UserStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateHostStatusRequest {

    @NotNull
    private UserStatus status;
}
