package com.andre.ezycollect.webhook.delivery;

import com.andre.ezycollect.config.WebhookProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Component
@RequiredArgsConstructor
public class RetryPolicy {

    private final WebhookProperties properties;

    public void apply(WebhookDelivery d, AttemptOutcome outcome) {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        if (outcome.is2xx()) {
            d.setStatus(DeliveryStatus.DELIVERED);
            d.setNextAttemptAt(null);
            d.setLastError(null);
            return;
        }
        if (outcome.is4xxNonRetryable()) {
            d.setStatus(DeliveryStatus.FAILED);
            d.setNextAttemptAt(null);
            d.setLastError(outcome.shortReason());
            return;
        }
        if (d.getAttempts() >= properties.maxAttempts()) {
            d.setStatus(DeliveryStatus.FAILED);
            d.setNextAttemptAt(null);
            d.setLastError(outcome.shortReason());
            return;
        }
        // attempts is 1-based AFTER the just-made attempt; use attempts-1 as index
        var backoff = properties.backoff().get(d.getAttempts() - 1);
        d.setStatus(DeliveryStatus.RETRYING);
        d.setNextAttemptAt(now.plus(backoff));
        d.setLastError(outcome.shortReason());
    }
}
