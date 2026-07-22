package com.mbevents._mb_events.repository;

import com.mbevents._mb_events.entity.PaymentIntent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentIntentRepository extends JpaRepository<PaymentIntent, UUID> {

    List<PaymentIntent> findByRegistrationId(UUID registrationId);

    Optional<PaymentIntent> findByStripeCheckoutSessionId(String stripeCheckoutSessionId);

    @Query("""
            SELECT pi FROM PaymentIntent pi
            JOIN FETCH pi.registration r
            JOIN FETCH r.event
            JOIN FETCH r.ticketType
            WHERE pi.stripeCheckoutSessionId = :sessionId
            """)
    Optional<PaymentIntent> findByStripeCheckoutSessionIdWithDetails(
            @Param("sessionId") String sessionId
    );

    void deleteByRegistrationId(UUID registrationId);
}
