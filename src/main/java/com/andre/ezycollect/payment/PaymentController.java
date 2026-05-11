package com.andre.ezycollect.payment;

import com.andre.ezycollect.payment.dto.CreatePaymentRequest;
import com.andre.ezycollect.payment.dto.PaymentResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService service;

    @Operation(summary = "Create a payment")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Payment created",
            content = @Content(schema = @Schema(implementation = PaymentResponse.class),
                examples = @ExampleObject(value = """
                    {"id":"01913f7a-1e62-7b4c-9a01-77b9d2a9d8aa","firstName":"Andre",
                     "lastName":"Peres","zipCode":"01310-100","cardLast4":"1111",
                     "status":"SUCCESS","createdAt":"2026-05-10T14:23:45Z"}"""))),
        @ApiResponse(responseCode = "400", description = "Validation failed"),
        @ApiResponse(responseCode = "422", description = "Gateway declined the card")
    })
    @PostMapping
    public ResponseEntity<PaymentResponse> create(@Valid @RequestBody CreatePaymentRequest req) {
        PaymentResponse resp = service.create(req);
        return ResponseEntity.created(URI.create("/payments/" + resp.id())).body(resp);
    }

    @Operation(summary = "Get a payment by id")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Payment found"),
        @ApiResponse(responseCode = "404", description = "Payment not found")
    })
    @GetMapping("/{id}")
    public PaymentResponse get(@PathVariable UUID id) {
        return service.get(id);
    }
}
