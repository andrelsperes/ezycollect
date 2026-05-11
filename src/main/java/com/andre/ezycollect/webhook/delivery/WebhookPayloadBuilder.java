package com.andre.ezycollect.webhook.delivery;

import com.andre.ezycollect.payment.Payment;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class WebhookPayloadBuilder {

    public Map<String, Object> buildBasePayload(String event, Payment payment) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", payment.getId().toString());
        data.put("firstName", payment.getFirstName());
        data.put("lastName", payment.getLastName());
        data.put("zipCode", payment.getZipCode());
        data.put("cardLast4", payment.getCardLast4());
        data.put("status", payment.getStatus().name());
        data.put("createdAt", payment.getCreatedAt().toString());

        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("event", event);
        envelope.put("occurredAt", OffsetDateTime.now(ZoneOffset.UTC).toString());
        envelope.put("data", data);
        return envelope;
    }

    public Map<String, Object> enrichForSend(Map<String, Object> base,
                                             UUID deliveryId, int attempt) {
        Map<String, Object> enriched = new LinkedHashMap<>(base);
        enriched.put("deliveryId", deliveryId.toString());
        enriched.put("attempt", attempt);
        return enriched;
    }
}
