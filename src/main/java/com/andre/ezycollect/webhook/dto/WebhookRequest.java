package com.andre.ezycollect.webhook.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

import java.util.List;

public record WebhookRequest(
    @Schema(example = "https://example.com/hooks/payment")
    @NotBlank @Size(max = 2048)
    @Pattern(regexp = "^https?://.+", message = "must be an http or https URL")
    @URL String url,

    @Schema(example = "[\"payment.created\"]")
    @NotEmpty List<@NotBlank String> events
) {}
