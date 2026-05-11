package com.andre.ezycollect.webhook.delivery;

import com.andre.ezycollect.payment.Payment;
import com.andre.ezycollect.webhook.Webhook;
import com.andre.ezycollect.webhook.WebhookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WebhookDeliveryService {

    private final WebhookRepository webhookRepository;
    private final WebhookDeliveryRepository deliveryRepository;
    private final WebhookPayloadBuilder payloadBuilder;

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueueForEvent(String event, Payment payment) {
        List<Webhook> subs = webhookRepository.findActiveByEvent(event);
        if (subs.isEmpty()) return;
        Map<String, Object> base = payloadBuilder.buildBasePayload(event, payment);
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        for (Webhook w : subs) {
            deliveryRepository.save(WebhookDelivery.builder()
                .id(UUID.randomUUID())
                .webhook(w)
                .payment(payment)
                .event(event)
                .payload(base)
                .status(DeliveryStatus.PENDING)
                .attempts(0)
                .nextAttemptAt(now)
                .createdAt(now)
                .updatedAt(now)
                .build());
        }
    }
}
