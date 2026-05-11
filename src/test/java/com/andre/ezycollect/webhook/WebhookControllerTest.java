package com.andre.ezycollect.webhook;

import com.andre.ezycollect.common.GlobalExceptionHandler;
import com.andre.ezycollect.webhook.dto.*;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(WebhookController.class)
@Import(GlobalExceptionHandler.class)
class WebhookControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean WebhookService service;

    @Test
    void createReturns201() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.create(any())).thenReturn(new WebhookResponse(
            id, "https://example.com/hooks", List.of("payment.created"),
            OffsetDateTime.now(), OffsetDateTime.now()));

        mvc.perform(post("/webhooks").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"url":"https://example.com/hooks","events":["payment.created"]}"""))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", "/webhooks/" + id));
    }

    @Test
    void unknownEventReturns400() throws Exception {
        when(service.create(any()))
            .thenThrow(new IllegalArgumentException("Unknown event: bogus"));

        mvc.perform(post("/webhooks").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"url":"https://example.com/hooks","events":["bogus"]}"""))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("invalid_request"));
    }

    @Test
    void getReturns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.get(id)).thenThrow(new EntityNotFoundException("Webhook " + id + " not found"));
        mvc.perform(get("/webhooks/{id}", id))
            .andExpect(status().isNotFound());
    }

    @Test
    void deleteReturns204() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(delete("/webhooks/{id}", id))
            .andExpect(status().isNoContent());
        verify(service).delete(id);
    }
}
