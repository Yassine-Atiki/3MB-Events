package com.mbevents._mb_events.repository;

import com.mbevents._mb_events.entity.HostActivationToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface HostActivationTokenRepository extends JpaRepository<HostActivationToken, UUID> {

    Optional<HostActivationToken> findByTokenHash(String tokenHash);
}
