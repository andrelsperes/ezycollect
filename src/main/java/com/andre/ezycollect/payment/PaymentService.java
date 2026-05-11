package com.andre.ezycollect.payment;

import com.andre.ezycollect.common.GatewayDeclinedException;
import com.andre.ezycollect.gateway.*;
import com.andre.ezycollect.payment.dto.CreatePaymentRequest;
import com.andre.ezycollect.payment.dto.PaymentResponse;
import com.andre.ezycollect.webhook.delivery.WebhookDeliveryService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository repository;
    private final PaymentGateway gateway;
    private final WebhookDeliveryService deliveryService;

    @Transactional
    public PaymentResponse create(CreatePaymentRequest req) {
        GatewayResponse resp = gateway.charge(new ChargeRequest(
            req.cardNumber(), req.firstName(), req.lastName(), req.zipCode()));
        if (resp instanceof GatewayResponse.Approved a) {
            return persistSuccess(req, a);
        }
        if (resp instanceof GatewayResponse.Declined d) {
            return persistFailureAndThrow(req, d);
        }
        // Unreachable: GatewayResponse is sealed with only Approved/Declined.
        throw new IllegalStateException("Unknown GatewayResponse type: " + resp);
    }

    @Transactional(readOnly = true)
    public PaymentResponse get(UUID id) {
        Payment p = repository.findById(id).orElseThrow(
            () -> new EntityNotFoundException("Payment " + id + " not found"));
        return PaymentResponse.from(p);
    }

    private PaymentResponse persistSuccess(CreatePaymentRequest req, GatewayResponse.Approved a) {
        Payment p = Payment.builder()
            .id(UUID.randomUUID())
            .firstName(req.firstName())
            .lastName(req.lastName())
            .zipCode(req.zipCode())
            .cardLast4(a.last4())
            .cardBrand(a.brand())
            .gatewayToken(a.token())
            .status(PaymentStatus.SUCCESS)
            .createdAt(OffsetDateTime.now(ZoneOffset.UTC))
            .build();
        Payment saved = repository.save(p);
        deliveryService.enqueueForEvent("payment.created", saved);
        return PaymentResponse.from(saved);
    }

    private PaymentResponse persistFailureAndThrow(CreatePaymentRequest req, GatewayResponse.Declined d) {
        Payment p = Payment.builder()
            .id(UUID.randomUUID())
            .firstName(req.firstName())
            .lastName(req.lastName())
            .zipCode(req.zipCode())
            .cardLast4(req.cardNumber().substring(req.cardNumber().length() - 4))
            .gatewayToken("")
            .status(PaymentStatus.FAILED)
            .gatewayError(d.reason())
            .createdAt(OffsetDateTime.now(ZoneOffset.UTC))
            .build();
        repository.save(p);
        throw new GatewayDeclinedException(d.reason());
    }
}
