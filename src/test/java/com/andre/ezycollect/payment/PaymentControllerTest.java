package com.andre.ezycollect.payment;

import com.andre.ezycollect.common.GatewayDeclinedException;
import com.andre.ezycollect.common.GlobalExceptionHandler;
import com.andre.ezycollect.payment.dto.PaymentResponse;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
// IMPORTANT: in Spring Boot 4, @WebMvcTest moved to:
//   org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
// (formerly org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest in 3.x)
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PaymentController.class)
@Import(GlobalExceptionHandler.class)
class PaymentControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean PaymentService service;

    @Test
    void createReturns201() throws Exception {
        PaymentResponse r = new PaymentResponse(UUID.randomUUID(), "Andre", "Peres",
            "01310-100", "1111", PaymentStatus.SUCCESS,
            OffsetDateTime.now(ZoneOffset.UTC));
        when(service.create(any())).thenReturn(r);

        mvc.perform(post("/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"firstName":"Andre","lastName":"Peres","zipCode":"01310-100",
                     "cardNumber":"4111111111111111"}"""))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.cardLast4").value("1111"))
            .andExpect(jsonPath("$.cardNumber").doesNotExist());
    }

    @Test
    void invalidLuhnReturns400() throws Exception {
        mvc.perform(post("/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"firstName":"Andre","lastName":"Peres","zipCode":"01310-100",
                     "cardNumber":"4111111111111112"}"""))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("validation_failed"));
    }

    @Test
    void declinedReturns422() throws Exception {
        when(service.create(any())).thenThrow(new GatewayDeclinedException("insufficient_funds"));

        mvc.perform(post("/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"firstName":"Andre","lastName":"Peres","zipCode":"01310-100",
                     "cardNumber":"4012888888881881"}"""))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.error").value("gateway_declined"))
            .andExpect(jsonPath("$.gatewayError").value("insufficient_funds"));
    }

    @Test
    void getReturns200() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.get(id)).thenReturn(new PaymentResponse(id, "A", "B", "00000",
            "1111", PaymentStatus.SUCCESS, OffsetDateTime.now(ZoneOffset.UTC)));

        mvc.perform(get("/payments/{id}", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id.toString()));
    }

    @Test
    void getReturns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.get(id)).thenThrow(new EntityNotFoundException("Payment " + id + " not found"));

        mvc.perform(get("/payments/{id}", id))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error").value("not_found"));
    }
}
