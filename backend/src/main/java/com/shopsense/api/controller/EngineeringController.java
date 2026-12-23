package com.shopsense.api.controller;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/ai/engineering")
public class EngineeringController {
    private static final Set<String> CATEGORIES = Set.of("electronics", "home-kitchen", "groceries", "fashion",
        "beauty", "sports-fitness", "travel", "furniture-decor", "gaming", "books-stationery", "automotive", "pet-supplies");
    private final String graphUrl;
    private final RestClient client;
    public EngineeringController(@Value("${LANGGRAPH_URL:}") String graphUrl) {
        this.graphUrl = graphUrl;
        var http = java.net.http.HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(20));
        this.client = RestClient.builder().requestFactory(factory).build();
    }
    @GetMapping("/shortlist")
    public JsonNode shortlist(@RequestParam String category, @RequestParam BigDecimal budget, @RequestParam(defaultValue = "") String preference) {
        if (preference.length() > 240 || !CATEGORIES.contains(category) || budget.signum() <= 0 || budget.compareTo(new BigDecimal("1000000")) > 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid category or budget");
        if (graphUrl.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "LangGraph is not configured");
        try {
            // Host is deployment configuration, never user-controlled.
            return client.post().uri(graphUrl.replaceAll("/+$", "") + "/shortlist")
                .body(Map.of("category", category, "budget", budget, "preference", preference)).retrieve().body(JsonNode.class);
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "LangGraph service unavailable");
        }
    }
}
