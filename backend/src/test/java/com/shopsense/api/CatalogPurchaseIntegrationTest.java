package com.shopsense.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopsense.api.entity.Product;
import com.shopsense.api.repository.CategoryRepository;
import com.shopsense.api.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import com.shopsense.api.config.CatalogStockSocket.StockChanged;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Isolated test database: H2 by default, dedicated throwaway PostgreSQL service in CI. */
@SpringBootTest(properties = {
    "spring.datasource.driver-class-name=${SHOPSENSE_TEST_DB_DRIVER:org.h2.Driver}",
    "spring.datasource.url=${SHOPSENSE_TEST_DB_URL:jdbc:h2:mem:catalog-purchase;MODE=PostgreSQL;DB_CLOSE_DELAY=-1}",
    "spring.datasource.username=${SHOPSENSE_TEST_DB_USERNAME:sa}",
    "spring.datasource.password=${SHOPSENSE_TEST_DB_PASSWORD:}",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "shopsense.demo.accounts-enabled=false",
    "shopsense.jwt.secret=integration-test-only-secret-at-least-thirty-two-characters"
})
@AutoConfigureMockMvc
@RecordApplicationEvents
class CatalogPurchaseIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ApplicationEvents events;
    @Autowired ObjectMapper json;
    @Autowired ProductRepository products;
    @Autowired CategoryRepository categories;
    @Autowired @Qualifier("seedDemoData") CommandLineRunner seed;

    @org.springframework.boot.test.context.TestConfiguration
    static class LegacyCatalogFixture {
        @org.springframework.context.annotation.Bean
        CommandLineRunner legacyFixture(CategoryRepository categories, ProductRepository products) {
            return new FixtureRunner(categories, products);
        }
        record FixtureRunner(CategoryRepository categories, ProductRepository products)
                implements CommandLineRunner, org.springframework.core.Ordered {
            @Override public int getOrder() { return -100; }
            @Override public void run(String... args) {
                var c = new com.shopsense.api.entity.Category();
                c.setName("Electronics"); c.setSlug("electronics");
                c = categories.saveAndFlush(c);
                Product duplicate = new Product();
                duplicate.setCategory(c); duplicate.setProductType("Headphones");
                duplicate.setName("Legacy Headphones"); duplicate.setBrand("Legacy");
                duplicate.setSlug("legacy-headphones"); duplicate.setSku("CAT-LEGACY-INTEGRATION");
                duplicate.setDescription("Legacy demo listing"); duplicate.setShortDescription("Legacy demo listing");
                duplicate.setPrice(new BigDecimal("1234.00")); duplicate.setStock(6);
                products.saveAndFlush(duplicate);
            }
        }
    }

    @Test void archivedLegacyProductAndAll24SpatialProductsSupportCommerce() throws Exception {
        UUID oldId = products.findBySku("CAT-LEGACY-INTEGRATION").orElseThrow().getId();
        assertTrue(products.findById(oldId).orElseThrow().isArchived());
        assertEquals(6, products.findById(oldId).orElseThrow().getStock());
        mvc.perform(get("/api/products/" + oldId)).andExpect(status().isNotFound());
        mvc.perform(get("/api/products/slug/legacy-headphones")).andExpect(status().isNotFound());
        mvc.perform(get("/api/categories")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(12));
        mvc.perform(get("/api/products/photographed")).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").exists());
        var catalog = json.readTree(mvc.perform(get("/api/products").param("size","50"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(24))
            .andReturn().getResponse().getContentAsString()).get("content");
        var counts = new java.util.HashMap<String, Integer>();
        String token = createTestSession("spatial-all@example.invalid");
        for (var row : catalog) {
            String id = row.get("id").asText();
            String image = row.get("imageUrl").asText();
            assertTrue(image.startsWith("/catalog/") && image.endsWith(".jpg"));
            counts.merge(row.get("categoryName").asText(), 1, Integer::sum);
            mvc.perform(get("/api/products/slug/" + row.get("slug").asText())).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));
            var p = products.findById(UUID.fromString(id)).orElseThrow();
            // The concurrency test may have depleted one row in this disposable database.
            if (p.getStock() < 2) { p.setStock(2); products.saveAndFlush(p); }
            String body = "{\"productId\":\"" + id + "\"}";
            mvc.perform(post("/api/wishlist").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());
            mvc.perform(post("/api/cart/items").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body.replace("}", ",\"quantity\":1}"))).andExpect(status().isOk());
        }
        assertEquals(12, counts.size());
        assertTrue(counts.values().stream().allMatch(n -> n == 2));
        mvc.perform(get("/api/wishlist").header("Authorization", "Bearer " + token)).andExpect(status().isOk())
            .andExpect(jsonPath("$.items.length()").value(24));
        mvc.perform(get("/api/cart").header("Authorization", "Bearer " + token)).andExpect(status().isOk())
            .andExpect(jsonPath("$.itemCount").value(24));
        mvc.perform(post("/api/cart/items").header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON).content("{\"productId\":\"" + oldId + "\",\"quantity\":1}"))
            .andExpect(status().isNotFound());
        assertEquals(201, checkout(token));
        assertTrue(events.stream(StockChanged.class).count() >= 24);
        mvc.perform(get("/api/cart").header("Authorization", "Bearer " + token)).andExpect(status().isOk())
            .andExpect(jsonPath("$.itemCount").value(0));
        mvc.perform(get("/api/orders").header("Authorization", "Bearer " + token)).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].items.length()").value(24));
        var first = UUID.fromString(catalog.get(0).get("id").asText());
        int stock = products.findById(first).orElseThrow().getStock();
        seed.run();
        assertEquals(stock, products.findById(first).orElseThrow().getStock());
        mvc.perform(get("/api/products").param("size","50")).andExpect(jsonPath("$.totalElements").value(24));
        mvc.perform(post("/api/ai/search").contentType(MediaType.APPLICATION_JSON).content("{\"query\":\"Studio Wireless Headphones\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.products[0].sku").value("SS3D-HEADPHONES"));
        mvc.perform(post("/api/ai/assistant").contentType(MediaType.APPLICATION_JSON)
            .content("{\"query\":\"yoga mat under 1000\"}")).andExpect(status().isOk())
            .andExpect(jsonPath("$.products[0].sku").value("SS3D-MAT"));
        String firstId = catalog.get(0).get("id").asText(), secondId = catalog.get(1).get("id").asText();
        mvc.perform(post("/api/ai/compare").contentType(MediaType.APPLICATION_JSON)
            .content("{\"productIds\":[\"" + firstId + "\",\"" + secondId + "\"]}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.products.length()").value(2));
    }
    private String createTestSession(String email) throws Exception {
        String reply = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content("{\"firstName\":\"Test\",\"lastName\":\"Shopper\",\"email\":\"" + email + "\",\"password\":\"test-only-password\"}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(reply).get("token").asText();
    }

    private int checkout(String token) {
        try {
            return mvc.perform(post("/api/orders").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"shipping\":{\"fullName\":\"Test Shopper\",\"phone\":\"1234567890\",\"address\":\"Test address\",\"city\":\"Test City\",\"state\":\"Test State\",\"postalCode\":\"000000\",\"country\":\"India\"}}"))
                .andReturn().getResponse().getStatus();
        } catch (Exception ex) { throw new IllegalStateException(ex); }
    }

    @Test void concurrentCheckoutCannotOversellLastUnit() throws Exception {
        Product product = products.findFirstBySlugOrderByIdAsc("spatial-speaker").orElseThrow();
        product.setStock(1);
        UUID id = products.saveAndFlush(product).getId();
        String first = createTestSession("concurrent-first@example.invalid");
        String second = createTestSession("concurrent-second@example.invalid");
        for (String token : java.util.List.of(first, second)) {
            mvc.perform(post("/api/cart/items").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":\"" + id + "\",\"quantity\":1}"))
                .andExpect(status().isOk());
        }
        CompletableFuture<Integer> a = CompletableFuture.supplyAsync(() -> checkout(first));
        CompletableFuture<Integer> b = CompletableFuture.supplyAsync(() -> checkout(second));
        int statusA = a.get(15, TimeUnit.SECONDS);
        int statusB = b.get(15, TimeUnit.SECONDS);
        assertTrue((statusA == 201 && statusB == 409) || (statusA == 409 && statusB == 201),
            "Expected one successful purchase and one stock conflict, got " + statusA + " and " + statusB);
        assertEquals(0, products.findById(id).orElseThrow().getStock());
    }
}

