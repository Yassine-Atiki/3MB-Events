package com.mbevents._mb_events.repository;

import com.mbevents._mb_events.entity.TotpRecoveryCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface TotpRecoveryCodeRepository extends JpaRepository<TotpRecoveryCode, UUID> {

    List<TotpRecoveryCode> findByUserIdAndUsedAtIsNull(UUID userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from TotpRecoveryCode c where c.user.id = :userId")
    void deleteAllByUserId(@Param("userId") UUID userId);
}
