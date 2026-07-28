package com.mbevents._mb_events.repository;

import com.mbevents._mb_events.entity.EventHostAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EventHostAssignmentRepository extends JpaRepository<EventHostAssignment, UUID> {

    @Query("""
            SELECT a FROM EventHostAssignment a
            JOIN FETCH a.event e
            WHERE a.host.id = :hostId AND a.revokedAt IS NULL
            """)
    List<EventHostAssignment> findActiveByHostId(@Param("hostId") UUID hostId);

    @Query("""
            SELECT a FROM EventHostAssignment a
            JOIN FETCH a.host h
            WHERE a.event.id = :eventId AND a.revokedAt IS NULL
            """)
    List<EventHostAssignment> findActiveByEventId(@Param("eventId") UUID eventId);

    @Query("""
            SELECT a FROM EventHostAssignment a
            WHERE a.host.id = :hostId AND a.event.id = :eventId AND a.revokedAt IS NULL
            """)
    Optional<EventHostAssignment> findActiveAssignment(
            @Param("hostId") UUID hostId,
            @Param("eventId") UUID eventId);

    Optional<EventHostAssignment> findByHost_IdAndEvent_Id(UUID hostId, UUID eventId);

    @Query("""
            SELECT CASE WHEN COUNT(a) > 0 THEN TRUE ELSE FALSE END
            FROM EventHostAssignment a
            WHERE a.host.id = :hostId AND a.event.id = :eventId AND a.revokedAt IS NULL
            """)
    boolean existsActiveAssignment(@Param("hostId") UUID hostId, @Param("eventId") UUID eventId);

    List<EventHostAssignment> findByHost_Id(UUID hostId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM EventHostAssignment a WHERE a.host.id = :hostId")
    void deleteAllByHostId(@Param("hostId") UUID hostId);
}
