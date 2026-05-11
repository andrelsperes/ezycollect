package com.andre.ezycollect.webhook.dto;

import com.andre.ezycollect.webhook.Webhook;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record WebhookResponse(
    @Schema(example = "01913f7b-c3d4-7a99-8e1f-2c8d51d9a0bb") UUID id,
    @Schema(example = "https://example.com/hooks/payment") String url,
    @Schema(example = "[\"payment.created\"]") List<String> events,
    @Schema(example = "2026-05-10T14:25:00Z") OffsetDateTime createdAt,
    @Schema(example = "2026-05-10T14:25:00Z") OffsetDateTime updatedAt
) {
    public static WebhookResponse from(Webhook w) {
        return new WebhookResponse(w.getId(), w.getUrl(),
            List.of(w.getEvents()), w.getCreatedAt(), w.getUpdatedAt());
    }
}
