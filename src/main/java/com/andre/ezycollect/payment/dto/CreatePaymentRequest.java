package com.andre.ezycollect.payment.dto;

import com.andre.ezycollect.common.validation.LuhnCheck;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record CreatePaymentRequest(
    @Schema(example = "Andre") @NotBlank @Size(max = 100) String firstName,
    @Schema(example = "Peres") @NotBlank @Size(max = 100) String lastName,
    @Schema(example = "01310-100") @NotBlank @Size(max = 20) String zipCode,
    @Schema(example = "4111111111111111")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotBlank @Pattern(regexp = "\\d{13,19}") @LuhnCheck String cardNumber
) {
    @Override
    public String toString() {
        return "CreatePaymentRequest(firstName=" + firstName
            + ", lastName=" + lastName
            + ", zipCode=" + zipCode + ")";
    }
}
