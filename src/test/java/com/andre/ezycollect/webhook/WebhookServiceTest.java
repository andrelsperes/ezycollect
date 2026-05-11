package com.andre.ezycollect.webhook;

import com.andre.ezycollect.webhook.dto.WebhookPage;
import com.andre.ezycollect.webhook.dto.WebhookRequest;
import com.andre.ezycollect.webhook.dto.WebhookResponse;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.*;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class WebhookServiceTest {

    WebhookRepository repo;
    WebhookService service;

    @BeforeEach
    void setUp() {
        repo = mock(WebhookRepository.class);
        service = new WebhookService(repo);
        when(repo.save(any(Webhook.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void createPersistsAndReturnsDto() {
        WebhookRequest req = new WebhookRequest("https://x", List.of("payment.created"));
        WebhookResponse r = service.create(req);
        assertEquals("https://x", r.url());
        assertEquals(List.of("payment.created"), r.events());
        ArgumentCaptor<Webhook> cap = ArgumentCaptor.forClass(Webhook.class);
        verify(repo).save(cap.capture());
        assertNotNull(cap.getValue().getId());
        assertNull(cap.getValue().getDeletedAt());
    }

    @Test
    void createRejectsUnknownEvent() {
        assertThrows(IllegalArgumentException.class,
            () -> service.create(new WebhookRequest("https://x", List.of("bogus.event"))));
    }

    @Test
    void getThrowsWhenMissing() {
        UUID id = UUID.randomUUID();
        when(repo.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.get(id));
    }

    @Test
    void updateChangesUrlAndEventsAndBumpsUpdatedAt() {
        UUID id = UUID.randomUUID();
        OffsetDateTime created = OffsetDateTime.now(ZoneOffset.UTC).minusDays(1);
        Webhook existing = Webhook.builder().id(id).url("https://old")
            .events(new String[]{"payment.created"})
            .createdAt(created).updatedAt(created).build();
        when(repo.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(existing));

        WebhookResponse r = service.update(id,
            new WebhookRequest("https://new", List.of("payment.created")));
        assertEquals("https://new", r.url());
        assertTrue(r.updatedAt().isAfter(created));
    }

    @Test
    void deleteIsIdempotent() {
        UUID id = UUID.randomUUID();
        Webhook existing = Webhook.builder().id(id).url("https://x")
            .events(new String[]{"payment.created"})
            .createdAt(OffsetDateTime.now()).updatedAt(OffsetDateTime.now()).build();
        when(repo.findById(id)).thenReturn(Optional.of(existing));

        service.delete(id);
        assertNotNull(existing.getDeletedAt());

        // Second delete: still resolves without throwing
        service.delete(id);
    }

    @Test
    void deleteThrowsWhenNeverExisted() {
        UUID id = UUID.randomUUID();
        when(repo.findById(id)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.delete(id));
    }

    @Test
    void listReturnsPage() {
        Webhook w = Webhook.builder().id(UUID.randomUUID()).url("https://x")
            .events(new String[]{"payment.created"})
            .createdAt(OffsetDateTime.now()).updatedAt(OffsetDateTime.now()).build();
        when(repo.findAllByDeletedAtIsNull(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(w), PageRequest.of(0, 20), 1));

        WebhookPage page = service.list(0, 20);
        assertEquals(1, page.totalElements());
        assertEquals("https://x", page.content().get(0).url());
    }
}
