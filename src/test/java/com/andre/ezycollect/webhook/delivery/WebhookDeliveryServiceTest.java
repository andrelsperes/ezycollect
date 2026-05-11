package com.andre.ezycollect.webhook.delivery;

import com.andre.ezycollect.payment.Payment;
import com.andre.ezycollect.payment.PaymentStatus;
import com.andre.ezycollect.webhook.Webhook;
import com.andre.ezycollect.webhook.WebhookRepository;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class WebhookDeliveryServiceTest {

    WebhookRepository webhookRepo;
    WebhookDeliveryRepository deliveryRepo;
    WebhookPayloadBuilder builder;
    WebhookDeliveryService service;

    @BeforeEach
    void setUp() {
        webhookRepo = mock(WebhookRepository.class);
        deliveryRepo = mock(WebhookDeliveryRepository.class);
        builder = new WebhookPayloadBuilder();
        service = new WebhookDeliveryService(webhookRepo, deliveryRepo, builder);
    }

    @Test
    void noSubscribersIsNoOp() {
        when(webhookRepo.findActiveByEvent("payment.created")).thenReturn(List.of());
        service.enqueueForEvent("payment.created", samplePayment());
        verify(deliveryRepo, never()).save(any());
    }

    @Test
    void enqueuesOneRowPerSubscriber() {
        Webhook w1 = wh(); Webhook w2 = wh();
        when(webhookRepo.findActiveByEvent("payment.created")).thenReturn(List.of(w1, w2));

        service.enqueueForEvent("payment.created", samplePayment());

        ArgumentCaptor<WebhookDelivery> cap = ArgumentCaptor.forClass(WebhookDelivery.class);
        verify(deliveryRepo, times(2)).save(cap.capture());
        cap.getAllValues().forEach(d -> {
            assertEquals(DeliveryStatus.PENDING, d.getStatus());
            assertEquals(0, d.getAttempts());
            assertNotNull(d.getNextAttemptAt());
            assertEquals("payment.created", d.getPayload().get("event"));
            @SuppressWarnings("unchecked")
            var data = (java.util.Map<String, Object>) d.getPayload().get("data");
            assertEquals("1111", data.get("cardLast4"));
        });
    }

    private Webhook wh() {
        return Webhook.builder().id(UUID.randomUUID()).url("https://x")
            .events(new String[]{"payment.created"})
            .createdAt(OffsetDateTime.now()).updatedAt(OffsetDateTime.now()).build();
    }

    private Payment samplePayment() {
        return Payment.builder().id(UUID.randomUUID()).firstName("A").lastName("B")
            .zipCode("00000").cardLast4("1111").gatewayToken("tok")
            .status(PaymentStatus.SUCCESS)
            .createdAt(OffsetDateTime.now(ZoneOffset.UTC)).build();
    }
}
