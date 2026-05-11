package com.andre.ezycollect.webhook;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WebhookRepository extends JpaRepository<Webhook, UUID> {

    @Query(value = """
        SELECT * FROM webhooks
        WHERE deleted_at IS NULL AND :event = ANY(events)
        """, nativeQuery = true)
    List<Webhook> findActiveByEvent(@Param("event") String event);

    Page<Webhook> findAllByDeletedAtIsNull(Pageable pageable);

    Optional<Webhook> findByIdAndDeletedAtIsNull(UUID id);
}
