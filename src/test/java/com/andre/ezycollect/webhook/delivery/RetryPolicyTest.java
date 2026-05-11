package com.andre.ezycollect.webhook.delivery;

import com.andre.ezycollect.config.WebhookProperties;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RetryPolicyTest {

    private final RetryPolicy policy = new RetryPolicy(new WebhookProperties(
        3,
        List.of(Duration.ofSeconds(1), Duration.ofSeconds(5), Duration.ofMinutes(30)),
        new WebhookProperties.Dispatcher(50, Duration.ofSeconds(10)),
        new WebhookProperties.Http(Duration.ofSeconds(3), Duration.ofSeconds(5))
    ));

    @Test void httpOk200MarksDelivered() {
        WebhookDelivery d = bumpedTo(1);
        policy.apply(d, new AttemptOutcome(200, "ok", null));
        assertEquals(DeliveryStatus.DELIVERED, d.getStatus());
        assertNull(d.getNextAttemptAt());
        assertNull(d.getLastError());
    }

    @Test void http404MarksFailedImmediately() {
        WebhookDelivery d = bumpedTo(1);
        policy.apply(d, new AttemptOutcome(404, "", null));
        assertEquals(DeliveryStatus.FAILED, d.getStatus());
        assertNull(d.getNextAttemptAt());
        assertEquals("HTTP 404", d.getLastError());
    }

    @Test void http429SchedulesRetry() {
        WebhookDelivery d = bumpedTo(1);
        OffsetDateTime before = OffsetDateTime.now(ZoneOffset.UTC);
        policy.apply(d, new AttemptOutcome(429, "", null));
        assertEquals(DeliveryStatus.RETRYING, d.getStatus());
        assertTrue(d.getNextAttemptAt().isAfter(before));
    }

    @Test void http500SchedulesRetry() {
        WebhookDelivery d = bumpedTo(1);
        policy.apply(d, new AttemptOutcome(500, "boom", null));
        assertEquals(DeliveryStatus.RETRYING, d.getStatus());
    }

    @Test void networkErrorSchedulesRetry() {
        WebhookDelivery d = bumpedTo(1);
        policy.apply(d, new AttemptOutcome(null, null, "ConnectException"));
        assertEquals(DeliveryStatus.RETRYING, d.getStatus());
        assertEquals("ConnectException", d.getLastError());
    }

    @Test void backoffSelectionUsesAttemptIndex() {
        // attempts=1 means we just made the FIRST attempt -> use index 0 = 1s
        WebhookDelivery d = bumpedTo(1);
        OffsetDateTime before = OffsetDateTime.now(ZoneOffset.UTC);
        policy.apply(d, new AttemptOutcome(503, "", null));
        long delta = java.time.Duration.between(before, d.getNextAttemptAt()).toMillis();
        assertTrue(delta >= 1000 && delta < 2000, "Expected ~1s backoff, got " + delta + "ms");
    }

    @Test void exhaustedRetriesMarkFailed() {
        WebhookDelivery d = bumpedTo(3); // already at maxAttempts
        policy.apply(d, new AttemptOutcome(503, "", null));
        assertEquals(DeliveryStatus.FAILED, d.getStatus());
        assertNull(d.getNextAttemptAt());
    }

    private WebhookDelivery bumpedTo(int attempts) {
        return WebhookDelivery.builder()
            .id(UUID.randomUUID()).status(DeliveryStatus.PENDING)
            .attempts(attempts).build();
    }
}
