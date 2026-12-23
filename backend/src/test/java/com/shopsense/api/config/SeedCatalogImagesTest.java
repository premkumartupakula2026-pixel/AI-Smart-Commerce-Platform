package com.shopsense.api.config;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SeedCatalogImagesTest {
    @Test void exactPhotosOnly() {
        assertTrue(SeedCatalogImages.verifiedImage("logitech-g502-hero").contains("G502_Hero.jpg"));
        assertTrue(SeedCatalogImages.verifiedImage("canon-eos-r50").contains("Canon_EOS_R50_Black.jpg"));
        assertNull(SeedCatalogImages.verifiedImage("royal-canin-adult-dog-food"));
        assertNull(SeedCatalogImages.verifiedImage("furniture-decor-desks-ikea-0"));
        assertTrue(SeedCatalogImages.verifiedImage("samsung-galaxy-buds").contains("Samsung_Galaxy_Buds.jpg"));
        assertTrue(SeedCatalogImages.exampleForType("Headphones").contains("Bose_QuietComfort"));
        assertNull(SeedCatalogImages.exampleForType("Dog Food"));
        assertTrue(SeedCatalogImages.isLegacySeedPhoto("https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=200"));
        assertFalse(SeedCatalogImages.isLegacySeedPhoto("https://example.com/photo-1523275335684-37898b6baf30"));
    }
}
