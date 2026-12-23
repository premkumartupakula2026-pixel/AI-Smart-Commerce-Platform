package com.shopsense.api.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopsense.api.dto.AiDtos.SearchCriteria;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class GeminiService {
    private static final Logger log = LoggerFactory.getLogger(GeminiService.class);
    private static final Set<String> TOOLS = Set.of("searchProducts", "compareProducts", "checkStock", "getCartSummary", "addToCart", "addToWishlist");
    private final RestClient client;
    private final ObjectMapper mapper;
    private final String apiKey;
    @Value("${GEMINI_MODEL:gemini-2.0-flash}")
    private String model = "gemini-2.0-flash";

    public GeminiService(ObjectMapper mapper, @Value("${GEMINI_API_KEY:}") String apiKey) {
        this.mapper = mapper;
        this.apiKey = apiKey;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(5000);
        requestFactory.setReadTimeout(10000);
        this.client = RestClient.builder().requestFactory(requestFactory).build();
    }

    public record AgentPlan(String toolName, Map<String, Object> arguments) {}

    public Optional<SearchCriteria> extractCriteria(String query) {
        if (apiKey == null || apiKey.isBlank()) return Optional.empty();
        try {
            String prompt = "Return only valid JSON with keys category, productType, brand, maxPrice, minPrice, minRating, keywords. Interpret this ecommerce request, never invent a product: " + query;
            String body = client.post()
                .uri("https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent", model)
                .header("x-goog-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("contents", List.of(Map.of("parts", List.of(Map.of("text", prompt))))))
                .retrieve()
                .body(String.class);

            if (body == null || body.isBlank()) return Optional.empty();

            JsonNode root = mapper.readTree(body);
            String text = extractText(root);
            if (text == null || text.isBlank()) return Optional.empty();

            JsonNode json = mapper.readTree(sanitizeResponseJson(text));
            var keywords = new ArrayList<String>();
            json.path("keywords").forEach(node -> {
                if (node != null && !node.isNull()) keywords.add(node.asText());
            });
            return Optional.of(new SearchCriteria(
                textField(json, "category"),
                textField(json, "productType"),
                textField(json, "brand"),
                decimal(json, "maxPrice"),
                decimal(json, "minPrice"),
                decimal(json, "minRating"),
                keywords
            ));
        } catch (Exception failure) {
            log.warn("Gemini criteria unavailable; using catalog fallback ({})", failure.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    public Optional<AgentPlan> planAgentAction(String query) {
        if (apiKey == null || apiKey.isBlank()) return Optional.empty();
        try {
            Map<String, Object> toolDeclarations = Map.of("functionDeclarations", List.of(
                Map.of("name", "searchProducts", "parameters", Map.of("type", "object", "properties", Map.of("query", Map.of("type", "string")), "required", List.of("query"))),
                Map.of("name", "compareProducts", "parameters", Map.of("type", "object", "properties", Map.of("productIds", Map.of("type", "array", "items", Map.of("type", "string"))), "required", List.of("productIds"))),
                Map.of("name", "checkStock", "parameters", Map.of("type", "object", "properties", Map.of("productId", Map.of("type", "string")), "required", List.of("productId"))),
                Map.of("name", "getCartSummary", "parameters", Map.of("type", "object", "properties", Map.of())),
                Map.of("name", "addToCart", "parameters", Map.of("type", "object", "properties", Map.of("productId", Map.of("type", "string")), "required", List.of("productId"))),
                Map.of("name", "addToWishlist", "parameters", Map.of("type", "object", "properties", Map.of("productId", Map.of("type", "string")), "required", List.of("productId")))
            ));
            String prompt = "Choose at most one function for this shopping request. Never invent product IDs. Use database-backed tools. Request: " + query;
            String body = client.post()
                .uri("https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent", model)
                .header("x-goog-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))), "tools", List.of(toolDeclarations)))
                .retrieve()
                .body(String.class);
            if (body == null || body.isBlank()) return Optional.empty();
            JsonNode root = mapper.readTree(body);
            JsonNode functionCall = root.at("/candidates/0/content/parts/0/functionCall");
            if (functionCall.isMissingNode()) return Optional.empty();
            String name = functionCall.path("name").asText(null);
            if (name == null || !TOOLS.contains(name)) return Optional.empty();
            JsonNode args = functionCall.path("args");
            if (!args.isObject() && !args.isMissingNode()) return Optional.empty();
            Map<String, Object> arguments = args.isMissingNode() ? Map.of() : mapper.convertValue(args, new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {});
            return Optional.of(new AgentPlan(name, arguments));
        } catch (Exception failure) {
            log.warn("Gemini tool planning unavailable; using local routing ({})", failure.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    static String sanitizeResponseJson(String value) {
        if (value == null) return null;
        String cleaned = value.trim();
        cleaned = cleaned.replaceFirst("(?s)^```(?:json)?\\s*", "");
        cleaned = cleaned.replaceFirst("(?s)\\s*```$", "");
        cleaned = cleaned.replace("\r\n", "\n");
        // Never rewrite apostrophes or other valid JSON string content.
        try {
            new ObjectMapper().readTree(cleaned);
            return cleaned;
        } catch (com.fasterxml.jackson.core.JsonProcessingException ignored) {
            // Retain the legacy recovery path for non-standard model output.
        }
        cleaned = cleaned.replaceAll("(?<=\\{|,\\s|\\[\\s)([A-Za-z_][A-Za-z0-9_]*)\\s*:", "\"$1\":");
        cleaned = cleaned.replace("'", "\"");
        return cleaned;
    }

    private String extractText(JsonNode root) {
        JsonNode parts = root.path("candidates").path(0).path("content").path("parts");
        if (parts.isArray()) {
            for (JsonNode part : parts) {
                String text = part.path("text").asText(null);
                if (text != null && !text.isBlank()) return text;
            }
        }
        return root.at("/candidates/0/content/parts/0/text").asText(null);
    }

    private String textField(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isTextual() && !value.asText().isBlank() ? value.asText().strip() : null;
    }

    private BigDecimal decimal(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isNumber() ? value.decimalValue() : null;
    }
}
