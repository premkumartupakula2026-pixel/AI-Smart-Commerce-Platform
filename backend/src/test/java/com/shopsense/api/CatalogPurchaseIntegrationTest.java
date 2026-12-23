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

    @Test void preexistingDuplicateSlugDoesNotBreakStartupOrBuying() throws Exception {
        var original = products.findFirstBySlugOrderByIdAsc("electronics-headphones-sony-0").orElseThrow();
        Product duplicate = new Product();
        duplicate.setCategory(categories.findBySlug("electronics").orElseThrow());
        duplicate.setProductType("Headphones");
        duplicate.setName("Sony Headphones Series 1");
        duplicate.setBrand("Sony");
        duplicate.setSlug(original.getSlug());
        duplicate.setSku("CAT-LEGACY-INTEGRATION");
        duplicate.setDescription("Legacy demo listing");
        duplicate.setShortDescription("Legacy demo listing");
        duplicate.setPrice(new BigDecimal("1234.00"));
        duplicate.setStock(6);
        duplicate.setImageUrl("https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=200");
        UUID id = products.saveAndFlush(duplicate).getId();
        long productCount = products.count();
        seed.run();
        assertEquals(productCount, products.count());
        Product repaired = products.findById(id).orElseThrow();
        assertEquals("Demo Headphones – Sample 1", repaired.getName());
        assertEquals(6, repaired.getStock());
        assertEquals(0, repaired.getPrice().compareTo(new BigDecimal("1234")));
        assertTrue(repaired.getImageUrl().contains("Bose_QuietComfort"));
        assertTrue(repaired.getTags().contains("illustrative-image"));

        mvc.perform(get("/api/products/photographed")).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").exists());
        mvc.perform(get("/api/products").param("size","12")).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").exists());
        mvc.perform(get("/api/products/slug/" + original.getSlug())).andExpect(status().isOk());
        mvc.perform(get("/api/products/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id.toString()));
        String registration = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content("{\"firstName\":\"Test\",\"lastName\":\"Shopper\",\"email\":\"integration@example.invalid\",\"password\":\"test-only-password\"}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String token = json.readTree(registration).get("token").asText();
        mvc.perform(post("/api/cart/items").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
            .content("{\"productId\":\"" + id + "\",\"quantity\":1}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").exists())
            .andExpect(jsonPath("$.items[0].productId").value(id.toString())).andExpect(jsonPath("$.itemCount").value(1));
        mvc.perform(post("/api/orders").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
            .content("{\"shipping\":{\"fullName\":\"Test Shopper\",\"phone\":\"1234567890\",\"address\":\"Test address\",\"city\":\"Test City\",\"state\":\"Test State\",\"postalCode\":\"000000\",\"country\":\"India\"}}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.items[0].productId").value(id.toString()));
        assertEquals(5, products.findById(id).orElseThrow().getStock());
        assertTrue(events.stream(StockChanged.class).anyMatch(event -> event.productId().equals(id) && event.stock() == 5));
        mvc.perform(get("/api/cart").header("Authorization", "Bearer " + token)).andExpect(status().isOk()).andExpect(jsonPath("$.itemCount").value(0));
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
        Product product = products.findFirstBySlugOrderByIdAsc("apple-airpods-pro").orElseThrow();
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
