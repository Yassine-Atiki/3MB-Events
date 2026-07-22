package com.mbevents._mb_events.controller.user;

import com.mbevents._mb_events.dto.request.user.UpdateProfileRequest;
import com.mbevents._mb_events.dto.request.user.UpdateUserRoleRequest;
import com.mbevents._mb_events.dto.request.user.UpdateUserStatusRequest;
import com.mbevents._mb_events.dto.request.user.UserSearchParams;
import com.mbevents._mb_events.dto.response.common.PageResponse;
import com.mbevents._mb_events.dto.response.user.UserResponse;
import com.mbevents._mb_events.security.OwnershipGuard;
import com.mbevents._mb_events.service.user.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final OwnershipGuard ownershipGuard;

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public PageResponse<UserResponse> search(UserSearchParams params) {
        return userService.search(params);
    }

    @GetMapping("/{id}")
    public UserResponse getById(@PathVariable UUID id) {
        ownershipGuard.currentUser();
        return userService.getById(id);
    }

    @PatchMapping("/{id}")
    public UserResponse updateProfile(@PathVariable UUID id, @Valid @RequestBody UpdateProfileRequest request) {
        ownershipGuard.requireSelfOrAdmin(id);
        return userService.updateProfile(id, request);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/status")
    public UserResponse updateStatus(@PathVariable UUID id, @Valid @RequestBody UpdateUserStatusRequest request) {
        return userService.updateStatus(id, request);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/role")
    public UserResponse updateRole(@PathVariable UUID id, @Valid @RequestBody UpdateUserRoleRequest request) {
        return userService.updateRole(id, request);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable UUID id) {
        userService.delete(id);
    }
}
