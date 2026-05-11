package com.andre.ezycollect.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties(prefix = "webhooks")
public record WebhookProperties(
    int maxAttempts,
    List<Duration> backoff,
    Dispatcher dispatcher,
    Http http
) {
    public record Dispatcher(int batchSize, Duration fixedDelay) {}
    public record Http(Duration connectTimeout, Duration readTimeout) {}
}
