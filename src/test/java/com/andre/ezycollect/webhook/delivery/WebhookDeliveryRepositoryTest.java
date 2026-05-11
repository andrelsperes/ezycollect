package com.andre.ezycollect.webhook.delivery;

import com.andre.ezycollect.payment.*;
import com.andre.ezycollect.support.PostgresTestContainer;
import com.andre.ezycollect.webhook.Webhook;
import com.andre.ezycollect.webhook.WebhookRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class WebhookDeliveryRepositoryTest {

    @DynamicPropertySource
    static void dataSource(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", PostgresTestContainer.INSTANCE::getJdbcUrl);
        r.add("spring.datasource.username", PostgresTestContainer.INSTANCE::getUsername);
        r.add("spring.datasource.password", PostgresTestContainer.INSTANCE::getPassword);
    }

    @Autowired WebhookDeliveryRepository deliveryRepo;
    @Autowired WebhookRepository webhookRepo;
    @Autowired PaymentRepository paymentRepo;

    @Test
    void lockNextBatchSkipsFutureAndTerminalRows() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        Webhook w = webhookRepo.save(Webhook.builder().id(UUID.randomUUID())
            .url("https://x").events(new String[]{"payment.created"})
            .createdAt(now).updatedAt(now).build());
        Payment p = paymentRepo.save(Payment.builder().id(UUID.randomUUID())
            .firstName("A").lastName("B").zipCode("00000").cardLast4("1111")
            .gatewayToken("t").status(PaymentStatus.SUCCESS).createdAt(now).build());

        WebhookDelivery due = save(w, p, DeliveryStatus.PENDING, now.minusSeconds(1));
        save(w, p, DeliveryStatus.PENDING, now.plusMinutes(5));   // future
        save(w, p, DeliveryStatus.DELIVERED, null);                // terminal
        save(w, p, DeliveryStatus.FAILED, null);                   // terminal

        List<UUID> ids = deliveryRepo.lockNextBatch(10, OffsetDateTime.now(ZoneOffset.UTC));
        assertEquals(List.of(due.getId()), ids);
    }

    private WebhookDelivery save(Webhook w, Payment p, DeliveryStatus s, OffsetDateTime nextAt) {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        return deliveryRepo.save(WebhookDelivery.builder()
            .id(UUID.randomUUID()).webhook(w).payment(p).event("payment.created")
            .payload(Map.of("event", "payment.created"))
            .status(s).attempts(0).nextAttemptAt(nextAt)
            .createdAt(now).updatedAt(now).build());
    }
}
