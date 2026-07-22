package com.mbevents._mb_events.repository;

import com.mbevents._mb_events.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OrganizationRepository extends JpaRepository<Organization, UUID> {
    boolean existsBySlug(String slug);

    Optional<Organization> findByNameIgnoreCase(String name);
}
