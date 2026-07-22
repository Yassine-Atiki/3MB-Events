package com.mbevents._mb_events.dto.request.user;

import com.mbevents._mb_events.enums.UserRole;
import com.mbevents._mb_events.enums.UserStatus;
import lombok.Data;

@Data
public class UserSearchParams {
    private Integer page;
    private Integer size;
    private String sort;
    private String query;
    private UserRole role;
    private UserStatus status;
}
