package com.flashevent.booking.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Component
public class InventoryServiceClient {

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public InventoryServiceClient(RestTemplateBuilder builder,
                                  @Value("${inventory.service.url:}") String baseUrl) {
        this.restTemplate = builder.build();
        this.baseUrl = baseUrl;
    }

    public boolean isAvailable() {
        return baseUrl != null && !baseUrl.isBlank();
    }

    /** Reserve quantity for event. Returns true if reserved. */
    public boolean reserve(Long eventId, int quantity) {
        if (!isAvailable()) return false;
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        var body = Map.of("eventId", eventId, "quantity", quantity);
        var entity = new HttpEntity<>(body, headers);
        var response = restTemplate.postForEntity(baseUrl + "/inventory/reserve", entity, Map.class);
        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) return false;
        Object success = response.getBody().get("success");
        return Boolean.TRUE.equals(success);
    }

    /** Release quantity for event (Saga compensation). */
    public void release(Long eventId, int quantity) {
        if (!isAvailable()) return;
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        var body = Map.of("eventId", eventId, "quantity", quantity);
        var entity = new HttpEntity<>(body, headers);
        restTemplate.postForEntity(baseUrl + "/inventory/release", entity, Map.class);
    }
}
