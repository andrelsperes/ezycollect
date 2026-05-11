package com.andre.ezycollect.payment.dto;

import com.andre.ezycollect.payment.Payment;
import com.andre.ezycollect.payment.PaymentStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.UUID;

public record PaymentResponse(
    @Schema(example = "01913f7a-1e62-7b4c-9a01-77b9d2a9d8aa") UUID id,
    @Schema(example = "Andre")     String firstName,
    @Schema(example = "Peres")     String lastName,
    @Schema(example = "01310-100") String zipCode,
    @Schema(example = "1111")      String cardLast4,
    @Schema(example = "SUCCESS")   PaymentStatus status,
    @Schema(example = "2026-05-10T14:23:45Z") OffsetDateTime createdAt
) {
    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(p.getId(), p.getFirstName(), p.getLastName(),
            p.getZipCode(), p.getCardLast4(), p.getStatus(), p.getCreatedAt());
    }
}
