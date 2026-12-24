package com.shopsense.api.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopsense.api.entity.*;
import com.shopsense.api.repository.*;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Configuration
public class DemoDataConfig {
    record CatalogRow(String key, String category, String productType, String name, String color,
                      int price, String description, String sku, String image, String model) {}

    private static final Map<String, String> CATEGORY_NAMES = Map.ofEntries(
        Map.entry("electronics", "Electronics"), Map.entry("home-kitchen", "Home & Kitchen"),
        Map.entry("groceries", "Groceries"), Map.entry("fashion", "Fashion"),
        Map.entry("beauty", "Beauty & Personal Care"), Map.entry("sports-fitness", "Sports & Fitness"),
        Map.entry("travel", "Travel & Luggage"), Map.entry("furniture-decor", "Furniture & Decor"),
        Map.entry("gaming", "Gaming"), Map.entry("books-stationery", "Books & Stationery"),
        Map.entry("automotive", "Automotive"), Map.entry("pet-supplies", "Pet Supplies"));

    @Bean
    @org.springframework.core.annotation.Order(0)
    CommandLineRunner seedDemoData(CategoryRepository categories, ProductRepository products,
            UserRepository users, PasswordEncoder encoder, ObjectMapper json,
            TransactionTemplate transactions, EntityManager em,
            @Value("${shopsense.demo.accounts-enabled:false}") boolean demoAccounts) {
        return args -> {
            List<CatalogRow> rows;
            try (var input = getClass().getResourceAsStream("/spatial-catalog.json")) {
                if (input == null) throw new IllegalStateException("Spatial catalog manifest missing");
                rows = json.readValue(input, new TypeReference<List<CatalogRow>>() {});
            }
            var groups = rows.stream().collect(Collectors.groupingBy(CatalogRow::category, Collectors.counting()));
            var skus = rows.stream().map(CatalogRow::sku).collect(Collectors.toSet());
            if (rows.size() != 24 || skus.size() != 24 || !groups.keySet().equals(CATEGORY_NAMES.keySet())
                    || groups.values().stream().anyMatch(n -> n != 2))
                throw new IllegalStateException("Expected exactly two unique spatial products per category");
            transactions.executeWithoutResult(tx -> {
                if (demoAccounts) {
                    seedUser(users, encoder, "demo@shopsense.ai", "Demo", "User", "DemoPass!23", Role.CUSTOMER);
                    seedUser(users, encoder, "admin@shopsense.ai", "ShopSense", "Admin", "AdminPass!23", Role.ADMIN);
                }
                Map<String, Category> saved = new HashMap<>();
                CATEGORY_NAMES.forEach((slug, name) -> saved.put(slug, categories.findBySlug(slug).orElseGet(() -> {
                    Category c = new Category();
                    c.setName(name); c.setSlug(slug);
                    c.setDescription("Original ShopSense 3D demo products.");
                    return categories.save(c);
                })));
                Map.of("running", "sports-fitness", "outdoor", "travel", "home", "furniture-decor",
                    "accessories", "fashion").forEach((old, current) -> {
                    categories.findBySlug(old).ifPresent(legacy -> {
                        products.findByCategory(legacy).forEach(p -> p.setCategory(saved.get(current)));
                        products.flush();
                        categories.delete(legacy);
                    });
                });
                // Archive the replaced listings, retaining their IDs and historical order/review data.
                // Existing mapped products are never reset to full stock on restart.
                if (products.findBySku("SS3D-HEADPHONES").isEmpty()) {
                    em.createQuery("update Product p set p.archived = true where p.sku not in :skus and p.archived = false")
                        .setParameter("skus", skus).executeUpdate();
                }
                em.createQuery("delete from CartItem i where i.product.id in (select p.id from Product p where p.archived = true)").executeUpdate();
                em.createQuery("delete from WishlistItem i where i.product.id in (select p.id from Product p where p.archived = true)").executeUpdate();
                em.clear();
                for (CatalogRow row : rows) {
                    Product p = products.findBySku(row.sku()).orElseGet(() -> {
                        Product created = new Product();
                        created.setSku(row.sku()); created.setStock(30);
                        created.setPrice(BigDecimal.valueOf(row.price()));
                        created.setRating(BigDecimal.ZERO); created.setReviewCount(0);
                        return created;
                    });
                    if (p.isArchived()) continue;
                    p.setSlug("spatial-" + row.key());
                    p.setName(row.name()); p.setBrand("ShopSense Studio"); p.setCategory(em.getReference(Category.class, saved.get(row.category()).getId()));
                    p.setProductType(row.productType()); p.setColor(row.color());
                    p.setDescription(row.description() + " Original 3D concept product for the ShopSense demonstration; not a real manufacturer listing.");
                    p.setShortDescription(row.description()); p.setImageUrl(row.image());
                    p.setTags("demo-catalog,spatial-catalog,original-model," + row.productType());
                    products.save(p);
                }
                products.flush();
            });
        };
    }

    private void seedUser(UserRepository users, PasswordEncoder encoder, String email, String first,
                          String last, String password, Role role) {
        users.findByEmailIgnoreCase(email).orElseGet(() -> {
            User user = new User();
            user.setEmail(email); user.setFirstName(first); user.setLastName(last);
            user.setPasswordHash(encoder.encode(password)); user.setRole(role);
            return users.save(user);
        });
    }
}
