package com.andre.ezycollect.webhook.delivery;

import com.andre.ezycollect.config.WebhookProperties;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class WebhookDispatcher {

    private static final Logger log = LoggerFactory.getLogger(WebhookDispatcher.class);

    private final WebhookDeliveryRepository deliveryRepository;
    private final WebhookDeliveryAttemptRepository attemptRepository;
    private final WebhookHttpClient httpClient;
    private final WebhookPayloadBuilder payloadBuilder;
    private final RetryPolicy retryPolicy;
    private final WebhookProperties properties;
    private final ApplicationContext context;

    private WebhookDispatcher self() {
        return context.getBean(WebhookDispatcher.class);
    }

    @Scheduled(fixedDelayString = "${webhooks.dispatcher.fixed-delay:10s}")
    public void dispatch() {
        List<UUID> ids = deliveryRepository.lockNextBatch(
            properties.dispatcher().batchSize(),
            OffsetDateTime.now(ZoneOffset.UTC));
        for (UUID id : ids) {
            try {
                self().processOne(id);
            } catch (Exception ex) {
                log.error("Dispatcher failed processing delivery {}", id, ex);
            }
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processOne(UUID id) {
        WebhookDelivery d = deliveryRepository.findByIdForUpdate(id).orElse(null);
        if (d == null) return;
        if (d.getStatus() == DeliveryStatus.DELIVERED || d.getStatus() == DeliveryStatus.FAILED) return;

        int attemptNumber = d.getAttempts() + 1;
        var body = payloadBuilder.enrichForSend(d.getPayload(), d.getId(), attemptNumber);

        long start = System.currentTimeMillis();
        AttemptOutcome outcome = httpClient.post(d.getWebhook().getUrl(), body);
        int durationMs = (int) (System.currentTimeMillis() - start);

        attemptRepository.save(WebhookDeliveryAttempt.builder()
            .id(UUID.randomUUID())
            .deliveryId(d.getId())
            .attemptNumber(attemptNumber)
            .attemptedAt(OffsetDateTime.now(ZoneOffset.UTC))
            .httpStatus(outcome.httpStatus())
            .responseBody(outcome.responseBodyTruncated())
            .errorMessage(outcome.errorMessage())
            .durationMs(durationMs)
            .build());

        d.setAttempts(attemptNumber);
        d.setUpdatedAt(OffsetDateTime.now(ZoneOffset.UTC));
        retryPolicy.apply(d, outcome);
    }
}
