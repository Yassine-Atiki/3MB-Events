package com.mbevents._mb_events.repository;

import com.mbevents._mb_events.entity.Ticket;
import com.mbevents._mb_events.enums.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TicketRepository extends JpaRepository<Ticket, UUID> {

    Optional<Ticket> findByQrCode(String qrCode);

    List<Ticket> findByRegistrationId(UUID registrationId);

    void deleteByRegistrationId(UUID registrationId);

    void deleteByEventId(UUID eventId);

    List<Ticket> findByEventId(UUID eventId);

    @Query("""
            SELECT DISTINCT t FROM Ticket t
            LEFT JOIN FETCH t.registration
            WHERE t.event.id = :eventId
            """)
    List<Ticket> findByEventIdWithRegistration(@Param("eventId") UUID eventId);

    long countByEvent_IdAndStatus(UUID eventId, TicketStatus status);

    long countByEvent_Id(UUID eventId);
}
