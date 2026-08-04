package com.mbevents._mb_events.repository;

import com.mbevents._mb_events.entity.TicketType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface TicketTypeRepository extends JpaRepository<TicketType, UUID> {

    List<TicketType> findByEventId(UUID eventId);

    @Query("select coalesce(sum(t.quantitySold), 0) from TicketType t where t.event.id = :eventId")
    long sumQuantitySoldByEventId(@Param("eventId") UUID eventId);

    void deleteByEventId(UUID eventId);
}
