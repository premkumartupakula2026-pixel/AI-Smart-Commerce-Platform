package com.shopsense.api.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GeminiServiceTest {
    @Test
    void validJsonPreservesApostrophes() throws Exception {
        String input = "{\"brand\":\"Levi's\",\"keywords\":[\"women's jeans\"]}";
        var parsed = new ObjectMapper().readTree(GeminiService.sanitizeResponseJson(input));
        assertEquals("Levi's", parsed.path("brand").asText());
        assertEquals("women's jeans", parsed.path("keywords").get(0).asText());
    }

    @Test
    void missingKeyUsesFallbackWithoutNetworkCall() {
        var service = new GeminiService(new ObjectMapper(), "");
        assertTrue(service.extractCriteria("laptops").isEmpty());
        assertTrue(service.planAgentAction("laptops").isEmpty());
    }
}
