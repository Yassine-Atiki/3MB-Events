package com.mbevents._mb_events.repository;

import com.mbevents._mb_events.entity.RefundRequest;
import com.mbevents._mb_events.enums.RefundStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.UUID;

public interface RefundRequestRepository extends JpaRepository<RefundRequest, UUID>,
        JpaSpecificationExecutor<RefundRequest> {

    List<RefundRequest> findByRegistrationId(UUID registrationId);

    void deleteByRegistrationId(UUID registrationId);

    void deleteByEventId(UUID eventId);

    List<RefundRequest> findByEventId(UUID eventId);

    long countByEventIdAndStatus(UUID eventId, RefundStatus status);
}
