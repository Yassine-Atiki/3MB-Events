package com.mbevents._mb_events.repository;

import com.mbevents._mb_events.entity.Registration;
import com.mbevents._mb_events.enums.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RegistrationRepository extends JpaRepository<Registration, UUID>,
        JpaSpecificationExecutor<Registration> {

    List<Registration> findByEventId(UUID eventId);

    @Query("""
            SELECT DISTINCT r FROM Registration r
            LEFT JOIN FETCH r.ticketType
            LEFT JOIN FETCH r.event
            WHERE r.event.id = :eventId
            """)
    List<Registration> findByEventIdWithDetails(@Param("eventId") UUID eventId);

    List<Registration> findByEvent_IdIn(Collection<UUID> eventIds);

    void deleteByEventId(UUID eventId);

    boolean existsByEvent_IdAndParticipantEmailIgnoreCaseAndStatusNotIn(
            UUID eventId,
            String participantEmail,
            Collection<RegistrationStatus> excludedStatuses
    );

    Optional<Registration> findByEvent_IdAndParticipantEmailIgnoreCaseAndStatus(
            UUID eventId,
            String participantEmail,
            RegistrationStatus status
    );

    @Query("SELECT COALESCE(SUM(r.totalPrice), 0) FROM Registration r WHERE r.status IN :statuses")
    BigDecimal sumTotalPriceByStatusIn(@Param("statuses") Collection<RegistrationStatus> statuses);

    List<Registration> findByStatusAndCreatedAtBefore(RegistrationStatus status, Instant createdAtBefore);
}
