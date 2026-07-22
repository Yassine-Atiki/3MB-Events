package com.mbevents._mb_events.mapper;

import com.mbevents._mb_events.dto.response.user.UserResponse;
import com.mbevents._mb_events.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserResponse toResponse(User user) {
        if (user == null) {
            return null;
        }
        return UserResponse.builder()
                .id(user.getId().toString())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole())
                .status(user.getStatus())
                .organization(user.getOrganization())
                .organizationId(user.getOrganizationEntity() == null
                        ? null
                        : user.getOrganizationEntity().getId().toString())
                .phone(user.getPhone())
                .avatarUrl(user.getAvatarUrl())
                .createdAt(user.getCreatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .totpEnabled(user.isTotpEnabled())
                .build();
    }
}
