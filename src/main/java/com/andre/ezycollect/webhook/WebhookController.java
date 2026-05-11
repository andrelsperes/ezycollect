package com.andre.ezycollect.webhook;

import com.andre.ezycollect.webhook.dto.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/webhooks")
@RequiredArgsConstructor
public class WebhookController {

    private final WebhookService service;

    @Operation(summary = "Register a webhook")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Webhook created"),
        @ApiResponse(responseCode = "400", description = "Validation failed or unknown event")
    })
    @PostMapping
    public ResponseEntity<WebhookResponse> create(@Valid @RequestBody WebhookRequest req) {
        WebhookResponse resp = service.create(req);
        return ResponseEntity.created(URI.create("/webhooks/" + resp.id())).body(resp);
    }

    @Operation(summary = "List webhooks (active only)")
    @GetMapping
    public WebhookPage list(@RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "20") int size) {
        return service.list(page, size);
    }

    @Operation(summary = "Get webhook by id")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Webhook found"),
        @ApiResponse(responseCode = "404", description = "Webhook not found")
    })
    @GetMapping("/{id}")
    public WebhookResponse get(@PathVariable UUID id) { return service.get(id); }

    @Operation(summary = "Update webhook")
    @PutMapping("/{id}")
    public WebhookResponse update(@PathVariable UUID id,
                                  @Valid @RequestBody WebhookRequest req) {
        return service.update(id, req);
    }

    @Operation(summary = "Delete webhook (soft delete)")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Webhook deleted"),
        @ApiResponse(responseCode = "404", description = "Webhook not found")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
