package com.andre.ezycollect.webhook.delivery;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WebhookDeliveryRepository extends JpaRepository<WebhookDelivery, UUID> {

    @Query(value = """
        SELECT id FROM webhook_deliveries
        WHERE status IN ('PENDING','RETRYING') AND next_attempt_at <= :now
        ORDER BY next_attempt_at
        LIMIT :limit
        FOR UPDATE SKIP LOCKED
        """, nativeQuery = true)
    List<UUID> lockNextBatch(@Param("limit") int limit, @Param("now") OffsetDateTime now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM WebhookDelivery d WHERE d.id = :id")
    Optional<WebhookDelivery> findByIdForUpdate(@Param("id") UUID id);
}
