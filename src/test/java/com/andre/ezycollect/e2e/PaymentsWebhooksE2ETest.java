package com.andre.ezycollect.e2e;

import com.andre.ezycollect.support.PostgresTestContainer;
import com.andre.ezycollect.webhook.WebhookRepository;
import com.andre.ezycollect.webhook.delivery.DeliveryStatus;
import com.andre.ezycollect.webhook.delivery.WebhookDelivery;
import com.andre.ezycollect.webhook.delivery.WebhookDeliveryAttemptRepository;
import com.andre.ezycollect.webhook.delivery.WebhookDeliveryRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@TestPropertySource(properties = {
    "webhooks.backoff=1s,2s,3s,4s,5s",
    "webhooks.dispatcher.fixed-delay=500ms"
})
class PaymentsWebhooksE2ETest {

    static WireMockServer wm;

    @LocalServerPort int port;
    @Autowired TestRestTemplate http;
    @Autowired WebhookDeliveryRepository deliveryRepo;
    @Autowired WebhookDeliveryAttemptRepository attemptRepo;
    @Autowired WebhookRepository webhookRepo;
    final ObjectMapper json = new ObjectMapper();

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", PostgresTestContainer.INSTANCE::getJdbcUrl);
        r.add("spring.datasource.username", PostgresTestContainer.INSTANCE::getUsername);
        r.add("spring.datasource.password", PostgresTestContainer.INSTANCE::getPassword);
    }

    @BeforeAll static void start() {
        wm = new WireMockServer(options().dynamicPort());
        wm.start();
    }
    @AfterAll static void stop() { wm.stop(); }
    @BeforeEach void reset() {
        wm.resetAll();
        attemptRepo.deleteAll();
        deliveryRepo.deleteAll();
        webhookRepo.deleteAll();
    }

    @AfterEach void cleanup() {
        attemptRepo.deleteAll();
        deliveryRepo.deleteAll();
        webhookRepo.deleteAll();
    }

    @Test
    void happyPath_singleWebhookDelivered() {
        wm.stubFor(post("/hook").willReturn(aResponse().withStatus(200)));
        UUID webhookId = registerWebhook(wm.baseUrl() + "/hook");
        UUID paymentId = createPayment("4111111111111111");

        await(() -> wm.findAll(postRequestedFor(urlEqualTo("/hook"))).size() == 1);

        var deliveries = deliveryRepo.findAll();
        assertEquals(1, deliveries.size());
        assertEquals(DeliveryStatus.DELIVERED, deliveries.get(0).getStatus());
        assertEquals(webhookId, deliveries.get(0).getWebhook().getId());

        // payload contains the right id and attempt=1
        var requested = wm.findAll(postRequestedFor(urlEqualTo("/hook"))).get(0);
        JsonNode body = readJson(requested.getBodyAsString());
        assertEquals(paymentId.toString(), body.get("data").get("id").asText());
        assertEquals(1, body.get("attempt").asInt());
    }

    @Test
    void retryThenSuccessOn5xx() {
        wm.stubFor(post("/hook")
            .inScenario("retry").whenScenarioStateIs(com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED)
            .willReturn(aResponse().withStatus(503))
            .willSetStateTo("a1"));
        wm.stubFor(post("/hook")
            .inScenario("retry").whenScenarioStateIs("a1")
            .willReturn(aResponse().withStatus(503))
            .willSetStateTo("a2"));
        wm.stubFor(post("/hook")
            .inScenario("retry").whenScenarioStateIs("a2")
            .willReturn(aResponse().withStatus(200)));

        registerWebhook(wm.baseUrl() + "/hook");
        createPayment("4111111111111111");

        await(() -> {
            List<WebhookDelivery> all = deliveryRepo.findAll();
            return all.size() == 1 && all.get(0).getStatus() == DeliveryStatus.DELIVERED;
        });
        var d = deliveryRepo.findAll().get(0);
        assertEquals(3, d.getAttempts());
        assertEquals(3, wm.findAll(postRequestedFor(urlEqualTo("/hook"))).size());
    }

    @Test
    void permanent4xxFailsImmediately() {
        wm.stubFor(post("/hook").willReturn(aResponse().withStatus(404)));
        registerWebhook(wm.baseUrl() + "/hook");
        createPayment("4111111111111111");

        await(() -> {
            List<WebhookDelivery> all = deliveryRepo.findAll();
            return all.size() == 1 && all.get(0).getStatus() == DeliveryStatus.FAILED;
        });
        var d = deliveryRepo.findAll().get(0);
        assertEquals(1, d.getAttempts());
        // Wait a bit longer to confirm no further attempts arrive
        try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
        assertEquals(1, wm.findAll(postRequestedFor(urlEqualTo("/hook"))).size());
    }

    @Test
    void multipleWebhooksReceiveOneDeliveryEach() {
        wm.stubFor(post("/hook-a").willReturn(aResponse().withStatus(200)));
        wm.stubFor(post("/hook-b").willReturn(aResponse().withStatus(200)));
        registerWebhook(wm.baseUrl() + "/hook-a");
        registerWebhook(wm.baseUrl() + "/hook-b");
        createPayment("4111111111111111");

        await(() ->
            wm.findAll(postRequestedFor(urlEqualTo("/hook-a"))).size() == 1 &&
            wm.findAll(postRequestedFor(urlEqualTo("/hook-b"))).size() == 1);

        assertEquals(2, deliveryRepo.findAll().stream()
            .filter(d -> d.getStatus() == DeliveryStatus.DELIVERED).count());
    }

    @Test
    void deletedWebhookIsNotDelivered() {
        wm.stubFor(post("/hook").willReturn(aResponse().withStatus(200)));
        UUID id = registerWebhook(wm.baseUrl() + "/hook");
        ResponseEntity<Void> del = http.exchange(
            "http://localhost:" + port + "/webhooks/" + id, HttpMethod.DELETE,
            HttpEntity.EMPTY, Void.class);
        assertEquals(HttpStatus.NO_CONTENT, del.getStatusCode());

        createPayment("4111111111111111");
        try { Thread.sleep(2000); } catch (InterruptedException ignored) {}
        assertEquals(0, deliveryRepo.findAll().size());
    }

    @Test
    void declinedPaymentDoesNotCreateDelivery() {
        wm.stubFor(post("/hook").willReturn(aResponse().withStatus(200)));
        registerWebhook(wm.baseUrl() + "/hook");

        ResponseEntity<String> resp = http.postForEntity(
            "http://localhost:" + port + "/payments",
            jsonReq("{\"firstName\":\"A\",\"lastName\":\"B\",\"zipCode\":\"00000\","
                + "\"cardNumber\":\"4242424242420000\"}"),
            String.class);
        assertEquals(422, resp.getStatusCode().value());

        try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
        assertEquals(0, deliveryRepo.findAll().size());
        assertEquals(0, wm.findAll(postRequestedFor(urlEqualTo("/hook"))).size());
    }

    // ----- helpers -----

    private UUID registerWebhook(String url) {
        var resp = http.postForEntity("http://localhost:" + port + "/webhooks",
            jsonReq("{\"url\":\"" + url + "\",\"events\":[\"payment.created\"]}"),
            String.class);
        assertEquals(HttpStatus.CREATED, resp.getStatusCode());
        return UUID.fromString(readJson(resp.getBody()).get("id").asText());
    }

    private UUID createPayment(String pan) {
        var resp = http.postForEntity("http://localhost:" + port + "/payments",
            jsonReq("{\"firstName\":\"A\",\"lastName\":\"B\",\"zipCode\":\"00000\","
                + "\"cardNumber\":\"" + pan + "\"}"),
            String.class);
        assertEquals(HttpStatus.CREATED, resp.getStatusCode());
        return UUID.fromString(readJson(resp.getBody()).get("id").asText());
    }

    private HttpEntity<String> jsonReq(String body) {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, h);
    }

    private void await(java.util.concurrent.Callable<Boolean> condition) {
        Awaitility.await().atMost(Duration.ofSeconds(20))
            .pollInterval(Duration.ofMillis(200))
            .until(condition);
    }

    private JsonNode readJson(String s) {
        try { return json.readTree(s); }
        catch (Exception e) { throw new RuntimeException(e); }
    }
}
