package com.shopsense.api.config;

import java.util.Map;

/** Exact model photos, not manufacturer claims about demo price or stock. Credits: docs/catalog-images.md. */
final class SeedCatalogImages {
    private SeedCatalogImages() {}
    private static final Map<String, String> IMAGES = Map.of(
        "apple-airpods-pro", "https://thumb.wikimedia.org/wikipedia/commons/thumb/9/97/AirPods_Pro_2.jpg/960px-AirPods_Pro_2.jpg",
        "logitech-g502-hero", "https://thumb.wikimedia.org/wikipedia/commons/thumb/4/42/G502_Hero.jpg/500px-G502_Hero.jpg",
        "logitech-mx-master-3s", "https://thumb.wikimedia.org/wikipedia/commons/thumb/2/25/Logitech_MX_Master_3S_HS03.jpg/960px-Logitech_MX_Master_3S_HS03.jpg",
        "canon-eos-r50", "https://thumb.wikimedia.org/wikipedia/commons/thumb/6/62/Canon_EOS_R50_Black.jpg/960px-Canon_EOS_R50_Black.jpg"
    );
    static String verifiedImage(String slug) {
        return IMAGES.get(slug);
    }
}
