package com.andre.ezycollect.webhook.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.data.domain.Page;

import java.util.List;

public record WebhookPage(
    List<WebhookResponse> content,
    @Schema(example = "0") int page,
    @Schema(example = "20") int size,
    @Schema(example = "1") long totalElements,
    @Schema(example = "1") int totalPages
) {
    public static WebhookPage from(Page<WebhookResponse> p) {
        return new WebhookPage(p.getContent(), p.getNumber(), p.getSize(),
            p.getTotalElements(), p.getTotalPages());
    }
}
