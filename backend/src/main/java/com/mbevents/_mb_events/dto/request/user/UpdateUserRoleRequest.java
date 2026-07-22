package com.mbevents._mb_events.dto.request.user;

import com.mbevents._mb_events.enums.UserRole;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateUserRoleRequest {
    @NotNull
    private UserRole role;
}
