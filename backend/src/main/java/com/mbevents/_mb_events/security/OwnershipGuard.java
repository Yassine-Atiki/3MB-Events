package com.mbevents._mb_events.security;

import com.mbevents._mb_events.entity.Event;
import com.mbevents._mb_events.entity.Organization;
import com.mbevents._mb_events.entity.User;
import com.mbevents._mb_events.enums.UserRole;
import com.mbevents._mb_events.exception.ForbiddenException;
import com.mbevents._mb_events.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class OwnershipGuard {

    private final UserRepository userRepository;

    public Optional<UserPrincipal> currentUserOptional() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            return Optional.empty();
        }
        return Optional.of(principal);
    }

    public boolean isAuthenticated() {
        return currentUserOptional().isPresent();
    }

    public UserPrincipal currentUser() {
        return currentUserOptional()
                .orElseThrow(() -> new ForbiddenException("Authentication required", "FORBIDDEN"));
    }

    public UUID currentUserId() {
        return currentUser().getId();
    }

    public User currentUserEntity() {
        return userRepository.findById(currentUserId())
                .orElseThrow(() -> new ForbiddenException("Authentication required", "FORBIDDEN"));
    }

    public boolean isAdmin() {
        return currentUser().getRole() == UserRole.ADMIN;
    }

    public boolean isOrganizerOrAdmin() {
        UserRole role = currentUser().getRole();
        return role == UserRole.ORGANIZER || role == UserRole.ADMIN;
    }

    public boolean isHost() {
        return currentUser().getRole() == UserRole.HOST;
    }

    public boolean isHostOrOrganizerOrAdmin() {
        UserRole role = currentUser().getRole();
        return role == UserRole.HOST || role == UserRole.ORGANIZER || role == UserRole.ADMIN;
    }

    public void requireAdmin() {
        if (!isAdmin()) {
            throw new ForbiddenException("Admin privileges required", "FORBIDDEN");
        }
    }

    public void requireSelfOrAdmin(UUID userId) {
        UserPrincipal current = currentUser();
        if (current.getRole() != UserRole.ADMIN && !current.getId().equals(userId)) {
            throw new ForbiddenException("You may only access your own resource", "FORBIDDEN");
        }
    }

    /** Write/delete: event creator or platform admin. */
    public void requireEventOwnerOrAdmin(Event event) {
        requireEventWriteAccess(event);
    }

    public void requireEventWriteAccess(Event event) {
        UserPrincipal current = currentUser();
        if (current.getRole() == UserRole.ADMIN) {
            return;
        }
        if (event.getOrganizer() == null || !event.getOrganizer().getId().equals(current.getId())) {
            throw new ForbiddenException("You do not own this event", "FORBIDDEN");
        }
    }

    /** Read: same organization as the event organizer, or admin. */
    public void requireEventReadAccess(Event event) {
        if (!hasEventReadAccess(event)) {
            throw new ForbiddenException("You do not have access to this event", "FORBIDDEN");
        }
    }

    public boolean hasEventReadAccess(Event event) {
        if (!isAuthenticated()) {
            return false;
        }
        if (isAdmin()) {
            return true;
        }
        User current = currentUserEntity();
        User organizer = event.getOrganizer();
        return organizer != null && sameOrganization(current, organizer);
    }

    public boolean sameOrganization(User a, User b) {
        if (a == null || b == null) {
            return false;
        }
        Organization orgA = a.getOrganizationEntity();
        Organization orgB = b.getOrganizationEntity();
        return orgA != null && orgB != null && Objects.equals(orgA.getId(), orgB.getId());
    }

    public UUID currentOrganizationId() {
        Organization org = currentUserEntity().getOrganizationEntity();
        return org == null ? null : org.getId();
    }
}
