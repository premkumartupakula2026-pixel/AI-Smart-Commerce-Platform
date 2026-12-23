package com.shopsense.api.config;

import java.util.Map;

/** Exact model photos, not manufacturer claims about demo price or stock. Credits: docs/catalog-images.md. */
final class SeedCatalogImages {
    private SeedCatalogImages() {}
    private static final Map<String, String> IMAGES = Map.of(
        "apple-airpods-pro", "https://thumb.wikimedia.org/wikipedia/commons/thumb/9/97/AirPods_Pro_2.jpg/960px-AirPods_Pro_2.jpg",
        "logitech-g502-hero", "https://thumb.wikimedia.org/wikipedia/commons/thumb/4/42/G502_Hero.jpg/500px-G502_Hero.jpg",
        "logitech-mx-master-3s", "https://thumb.wikimedia.org/wikipedia/commons/thumb/2/25/Logitech_MX_Master_3S_HS03.jpg/960px-Logitech_MX_Master_3S_HS03.jpg",
        "canon-eos-r50", "https://thumb.wikimedia.org/wikipedia/commons/thumb/6/62/Canon_EOS_R50_Black.jpg/960px-Canon_EOS_R50_Black.jpg",
        "logitech-mx-keys", "https://thumb.wikimedia.org/wikipedia/commons/thumb/7/78/Logitech_MX_Keys_YR0073_Wireless_Keyboard.jpg/960px-Logitech_MX_Keys_YR0073_Wireless_Keyboard.jpg",
        "apple-airpods-3rd-gen", "https://thumb.wikimedia.org/wikipedia/commons/thumb/0/0c/AirPods_3.jpg/960px-AirPods_3.jpg",
        "apple-macbook-air", "https://thumb.wikimedia.org/wikipedia/commons/thumb/b/bc/MacBook_Air_.jpg/960px-MacBook_Air_.jpg",
        "ikea-bekant-desk", "https://thumb.wikimedia.org/wikipedia/commons/thumb/a/af/Ikea_Bekant_Sit_Stand_Desk_(19548014198).jpg/960px-Ikea_Bekant_Sit_Stand_Desk_(19548014198).jpg",
        "nike-pegasus", "https://thumb.wikimedia.org/wikipedia/commons/thumb/5/53/Nike_Running_Shoes.jpg/960px-Nike_Running_Shoes.jpg",
        "levis-501-original", "https://thumb.wikimedia.org/wikipedia/commons/thumb/f/f7/Levi%27s_501.jpg/500px-Levi%27s_501.jpg"
    );
    static String verifiedImage(String slug) {
        return IMAGES.get(slug);
    }
}
