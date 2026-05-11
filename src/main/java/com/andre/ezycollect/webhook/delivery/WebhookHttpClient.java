package com.andre.ezycollect.webhook.delivery;

import com.andre.ezycollect.config.WebhookProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

@Component
public class WebhookHttpClient {

    private static final int MAX_BODY = 500;

    private final RestClient client;

    public WebhookHttpClient(WebhookProperties props) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) props.http().connectTimeout().toMillis());
        factory.setReadTimeout((int) props.http().readTimeout().toMillis());
        this.client = RestClient.builder()
            .requestFactory(factory)
            .defaultHeader(HttpHeaders.USER_AGENT, "ezycollect-webhooks/1.0")
            .build();
    }

    public AttemptOutcome post(String url, Map<String, Object> body) {
        try {
            String response = client.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);
            return new AttemptOutcome(200, truncate(response), null);
        } catch (RestClientResponseException ex) {
            return new AttemptOutcome(ex.getStatusCode().value(),
                truncate(ex.getResponseBodyAsString()), null);
        } catch (ResourceAccessException ex) {
            return new AttemptOutcome(null, null, shortMsg(ex));
        } catch (Exception ex) {
            return new AttemptOutcome(null, null, shortMsg(ex));
        }
    }

    private String truncate(String s) {
        if (s == null) return null;
        return s.length() > MAX_BODY ? s.substring(0, MAX_BODY) : s;
    }

    private String shortMsg(Exception ex) {
        String m = ex.getClass().getSimpleName();
        return ex.getMessage() == null ? m : m + ": " + truncate(ex.getMessage());
    }
}
