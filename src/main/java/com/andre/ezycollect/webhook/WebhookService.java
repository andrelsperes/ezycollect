package com.andre.ezycollect.webhook;

import com.andre.ezycollect.webhook.dto.WebhookPage;
import com.andre.ezycollect.webhook.dto.WebhookRequest;
import com.andre.ezycollect.webhook.dto.WebhookResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WebhookService {

    public static final Set<String> ALLOWED_EVENTS = Set.of("payment.created");
    private static final int MAX_PAGE_SIZE = 100;

    private final WebhookRepository repository;

    @Transactional
    public WebhookResponse create(WebhookRequest req) {
        validateEvents(req);
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        Webhook w = Webhook.builder()
            .id(UUID.randomUUID())
            .url(req.url())
            .events(req.events().toArray(String[]::new))
            .createdAt(now)
            .updatedAt(now)
            .build();
        return WebhookResponse.from(repository.save(w));
    }

    @Transactional(readOnly = true)
    public WebhookResponse get(UUID id) {
        return WebhookResponse.from(repository.findByIdAndDeletedAtIsNull(id)
            .orElseThrow(() -> new EntityNotFoundException("Webhook " + id + " not found")));
    }

    @Transactional
    public WebhookResponse update(UUID id, WebhookRequest req) {
        validateEvents(req);
        Webhook w = repository.findByIdAndDeletedAtIsNull(id)
            .orElseThrow(() -> new EntityNotFoundException("Webhook " + id + " not found"));
        w.setUrl(req.url());
        w.setEvents(req.events().toArray(String[]::new));
        w.setUpdatedAt(OffsetDateTime.now(ZoneOffset.UTC));
        return WebhookResponse.from(w);
    }

    @Transactional
    public void delete(UUID id) {
        Webhook w = repository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Webhook " + id + " not found"));
        if (w.getDeletedAt() == null) {
            w.setDeletedAt(OffsetDateTime.now(ZoneOffset.UTC));
        }
    }

    @Transactional(readOnly = true)
    public WebhookPage list(int page, int size) {
        if (page < 0) throw new IllegalArgumentException("page must be >= 0");
        if (size < 1 || size > MAX_PAGE_SIZE)
            throw new IllegalArgumentException("size must be between 1 and " + MAX_PAGE_SIZE);
        var spring = repository.findAllByDeletedAtIsNull(PageRequest.of(page, size))
            .map(WebhookResponse::from);
        return WebhookPage.from(spring);
    }

    private void validateEvents(WebhookRequest req) {
        for (String e : req.events()) {
            if (!ALLOWED_EVENTS.contains(e)) {
                throw new IllegalArgumentException(
                    "Unknown event: " + e + ". Allowed: " + ALLOWED_EVENTS);
            }
        }
    }
}
