package com.andre.ezycollect.webhook.delivery;

import com.andre.ezycollect.config.WebhookProperties;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.*;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.junit.jupiter.api.Assertions.*;

class WebhookHttpClientTest {

    static WireMockServer wm;
    static WebhookHttpClient client;

    @BeforeAll
    static void start() {
        wm = new WireMockServer(options().dynamicPort());
        wm.start();
        WebhookProperties props = new WebhookProperties(5, List.of(),
            new WebhookProperties.Dispatcher(50, Duration.ofSeconds(10)),
            new WebhookProperties.Http(Duration.ofMillis(500), Duration.ofMillis(500)));
        client = new WebhookHttpClient(props);
    }

    @AfterAll static void stop() { wm.stop(); }
    @BeforeEach void reset() { wm.resetAll(); }

    @Test
    void successReturns2xx() {
        wm.stubFor(post("/hook").willReturn(aResponse().withStatus(200).withBody("ok")));
        AttemptOutcome o = client.post(wm.baseUrl() + "/hook", Map.of("k", "v"));
        assertTrue(o.is2xx());
        assertEquals(200, o.httpStatus());
    }

    @Test
    void serverErrorReturns500() {
        wm.stubFor(post("/hook").willReturn(aResponse().withStatus(503)));
        AttemptOutcome o = client.post(wm.baseUrl() + "/hook", Map.of());
        assertEquals(503, o.httpStatus());
        assertFalse(o.is2xx());
    }

    @Test
    void clientErrorReturns404AsNonRetryable() {
        wm.stubFor(post("/hook").willReturn(aResponse().withStatus(404)));
        AttemptOutcome o = client.post(wm.baseUrl() + "/hook", Map.of());
        assertTrue(o.is4xxNonRetryable());
    }

    @Test
    void unreachableHostHasNullStatus() {
        AttemptOutcome o = client.post("http://127.0.0.1:1/never", Map.of());
        assertNull(o.httpStatus());
        assertNotNull(o.errorMessage());
    }

    @Test
    void responseBodyIsTruncated() {
        String big = "x".repeat(2000);
        wm.stubFor(post("/hook").willReturn(aResponse().withStatus(500).withBody(big)));
        AttemptOutcome o = client.post(wm.baseUrl() + "/hook", Map.of());
        assertEquals(500, o.httpStatus());
        assertEquals(500, o.responseBodyTruncated().length());
    }
}
