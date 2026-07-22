package com.mbevents._mb_events.dto.request.user;

import com.mbevents._mb_events.enums.UserStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateUserStatusRequest {
    @NotNull
    private UserStatus status;
}
