package com.mbevents._mb_events.repository;

import com.mbevents._mb_events.entity.Event;
import com.mbevents._mb_events.enums.EventStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EventRepository extends JpaRepository<Event, UUID>, JpaSpecificationExecutor<Event> {

    Optional<Event> findBySlug(String slug);

    Optional<Event> findByPublicRegistrationTokenAndPublicRegistrationEnabledTrue(String publicRegistrationToken);

    boolean existsBySlug(String slug);

    Page<Event> findByOrganizerId(UUID organizerId, Pageable pageable);

    Page<Event> findByOrganizer_OrganizationEntity_Id(UUID organizationId, Pageable pageable);

    List<Event> findByOrganizerId(UUID organizerId);

    List<Event> findByOrganizer_OrganizationEntity_Id(UUID organizationId);

    long countByCategoryId(UUID categoryId);

    long countByOrganizerId(UUID organizerId);

    long countByStatus(EventStatus status);

    List<Event> findByStatusAndStartAtBetween(EventStatus status, Instant from, Instant to);

    @Query("SELECT c.name, COUNT(e) FROM Event e JOIN e.category c GROUP BY c.name")
    List<Object[]> countEventsGroupedByCategory();

    @Query("SELECT e.status, COUNT(e) FROM Event e GROUP BY e.status")
    List<Object[]> countEventsGroupedByStatus();
}
