package com.andre.ezycollect.webhook.delivery;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface WebhookDeliveryAttemptRepository
        extends JpaRepository<WebhookDeliveryAttempt, UUID> {
    List<WebhookDeliveryAttempt> findByDeliveryIdOrderByAttemptNumber(UUID deliveryId);
}
