package com.mbevents._mb_events.repository;

import com.mbevents._mb_events.entity.AuditLogEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLogEntry, UUID>,
        JpaSpecificationExecutor<AuditLogEntry> {

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM AuditLogEntry e WHERE e.actor.id = :userId")
    void deleteAllByActorId(@Param("userId") UUID userId);
}
