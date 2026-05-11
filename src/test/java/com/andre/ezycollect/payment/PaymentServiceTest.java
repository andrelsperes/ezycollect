package com.andre.ezycollect.payment;

import com.andre.ezycollect.common.GatewayDeclinedException;
import com.andre.ezycollect.gateway.*;
import com.andre.ezycollect.payment.dto.CreatePaymentRequest;
import com.andre.ezycollect.payment.dto.PaymentResponse;
import com.andre.ezycollect.webhook.delivery.WebhookDeliveryService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class PaymentServiceTest {

    PaymentRepository repo;
    PaymentGateway gateway;
    WebhookDeliveryService deliveryService;
    PaymentService service;

    @BeforeEach
    void setUp() {
        repo = mock(PaymentRepository.class);
        gateway = mock(PaymentGateway.class);
        deliveryService = mock(WebhookDeliveryService.class);
        service = new PaymentService(repo, gateway, deliveryService);
        when(repo.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void approvedPaymentIsPersistedAndWebhookEnqueued() {
        when(gateway.charge(any())).thenReturn(
            new GatewayResponse.Approved("tok_x", "VISA", "1111"));

        PaymentResponse r = service.create(req("4111111111111111"));

        assertEquals(PaymentStatus.SUCCESS, r.status());
        assertEquals("1111", r.cardLast4());

        ArgumentCaptor<Payment> cap = ArgumentCaptor.forClass(Payment.class);
        verify(repo).save(cap.capture());
        assertEquals("tok_x", cap.getValue().getGatewayToken());
        assertNull(cap.getValue().getGatewayError());

        verify(deliveryService).enqueueForEvent(eq("payment.created"), any(Payment.class));
    }

    @Test
    void declinedPaymentIsPersistedFailedAndThrowsAndDoesNotEnqueue() {
        when(gateway.charge(any())).thenReturn(
            new GatewayResponse.Declined("insufficient_funds"));

        GatewayDeclinedException ex = assertThrows(GatewayDeclinedException.class,
            () -> service.create(req("4111111111110000")));
        assertEquals("insufficient_funds", ex.getReason());

        ArgumentCaptor<Payment> cap = ArgumentCaptor.forClass(Payment.class);
        verify(repo).save(cap.capture());
        assertEquals(PaymentStatus.FAILED, cap.getValue().getStatus());
        assertEquals("insufficient_funds", cap.getValue().getGatewayError());

        verify(deliveryService, never()).enqueueForEvent(any(), any());
    }

    @Test
    void getReturnsPaymentWhenPresent() {
        UUID id = UUID.randomUUID();
        Payment p = Payment.builder().id(id).firstName("A").lastName("B")
            .zipCode("00000").cardLast4("1111").gatewayToken("t")
            .status(PaymentStatus.SUCCESS)
            .createdAt(java.time.OffsetDateTime.now()).build();
        when(repo.findById(id)).thenReturn(Optional.of(p));

        assertEquals(id, service.get(id).id());
    }

    @Test
    void getThrowsWhenMissing() {
        UUID id = UUID.randomUUID();
        when(repo.findById(id)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.get(id));
    }

    private CreatePaymentRequest req(String pan) {
        return new CreatePaymentRequest("Andre", "Peres", "01310-100", pan);
    }
}
