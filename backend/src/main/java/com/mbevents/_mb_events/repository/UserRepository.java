package com.mbevents._mb_events.repository;

import com.mbevents._mb_events.entity.User;
import com.mbevents._mb_events.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID>, JpaSpecificationExecutor<User> {

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByGoogleSubject(String googleSubject);

    boolean existsByEmailIgnoreCase(String email);

    long countByRole(UserRole role);

    List<User> findByCreatedAtAfter(Instant createdAt);

    List<User> findByOrganizationEntity_IdAndRole(UUID organizationId, UserRole role);
}
