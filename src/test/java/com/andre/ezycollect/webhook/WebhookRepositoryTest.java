package com.andre.ezycollect.webhook;

import com.andre.ezycollect.support.PostgresTestContainer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class WebhookRepositoryTest {

    @DynamicPropertySource
    static void dataSource(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", PostgresTestContainer.INSTANCE::getJdbcUrl);
        r.add("spring.datasource.username", PostgresTestContainer.INSTANCE::getUsername);
        r.add("spring.datasource.password", PostgresTestContainer.INSTANCE::getPassword);
    }

    @Autowired WebhookRepository repository;

    @Test
    void findActiveByEventReturnsOnlyActive() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        Webhook active = Webhook.builder().id(UUID.randomUUID()).url("https://a")
            .events(new String[]{"payment.created"}).createdAt(now).updatedAt(now).build();
        Webhook deleted = Webhook.builder().id(UUID.randomUUID()).url("https://b")
            .events(new String[]{"payment.created"}).createdAt(now).updatedAt(now)
            .deletedAt(now).build();
        Webhook other = Webhook.builder().id(UUID.randomUUID()).url("https://c")
            .events(new String[]{"unrelated.event"}).createdAt(now).updatedAt(now).build();
        repository.saveAll(java.util.List.of(active, deleted, other));

        var found = repository.findActiveByEvent("payment.created");
        assertEquals(1, found.size());
        assertEquals("https://a", found.get(0).getUrl());
    }
}
