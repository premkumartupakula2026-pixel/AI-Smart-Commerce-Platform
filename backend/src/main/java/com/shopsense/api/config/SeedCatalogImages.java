package com.shopsense.api.config;

import java.util.Map;

/** Exact model photos, not manufacturer claims about demo price or stock. Credits: docs/catalog-images.md. */
final class SeedCatalogImages {
    private SeedCatalogImages() {}
    private static final Map<String, String> IMAGES = Map.ofEntries(
        Map.entry("apple-airpods-pro", "https://thumb.wikimedia.org/wikipedia/commons/thumb/9/97/AirPods_Pro_2.jpg/960px-AirPods_Pro_2.jpg"),
        Map.entry("logitech-g502-hero", "https://thumb.wikimedia.org/wikipedia/commons/thumb/4/42/G502_Hero.jpg/500px-G502_Hero.jpg"),
        Map.entry("logitech-mx-master-3s", "https://thumb.wikimedia.org/wikipedia/commons/thumb/2/25/Logitech_MX_Master_3S_HS03.jpg/960px-Logitech_MX_Master_3S_HS03.jpg"),
        Map.entry("canon-eos-r50", "https://thumb.wikimedia.org/wikipedia/commons/thumb/6/62/Canon_EOS_R50_Black.jpg/960px-Canon_EOS_R50_Black.jpg"),
        Map.entry("logitech-mx-keys", "https://thumb.wikimedia.org/wikipedia/commons/thumb/7/78/Logitech_MX_Keys_YR0073_Wireless_Keyboard.jpg/960px-Logitech_MX_Keys_YR0073_Wireless_Keyboard.jpg"),
        Map.entry("apple-airpods-3rd-gen", "https://thumb.wikimedia.org/wikipedia/commons/thumb/0/0c/AirPods_3.jpg/960px-AirPods_3.jpg"),
        Map.entry("apple-macbook-air", "https://thumb.wikimedia.org/wikipedia/commons/thumb/b/bc/MacBook_Air_.jpg/960px-MacBook_Air_.jpg"),
        Map.entry("ikea-bekant-desk", "https://thumb.wikimedia.org/wikipedia/commons/thumb/a/af/Ikea_Bekant_Sit_Stand_Desk_(19548014198).jpg/960px-Ikea_Bekant_Sit_Stand_Desk_(19548014198).jpg"),
        Map.entry("nike-pegasus", "https://thumb.wikimedia.org/wikipedia/commons/thumb/5/53/Nike_Running_Shoes.jpg/960px-Nike_Running_Shoes.jpg"),
        Map.entry("levis-501-original", "https://thumb.wikimedia.org/wikipedia/commons/thumb/f/f7/Levi%27s_501.jpg/500px-Levi%27s_501.jpg"),
        Map.entry("delonghi-coffee-maker", "https://thumb.wikimedia.org/wikipedia/commons/thumb/2/28/DeLonghi_Kaffeevollautomat.jpg/960px-DeLonghi_Kaffeevollautomat.jpg"),
        Map.entry("bose-quietcomfort", "https://thumb.wikimedia.org/wikipedia/commons/thumb/d/d6/Bose_QuietComfort_35_II_Wireless_Headphones.jpg/960px-Bose_QuietComfort_35_II_Wireless_Headphones.jpg"),
        Map.entry("google-pixel", "https://thumb.wikimedia.org/wikipedia/commons/thumb/a/a3/GooglePixel3aAndroid12.jpg/500px-GooglePixel3aAndroid12.jpg"),
        Map.entry("samsung-galaxy-buds", "https://thumb.wikimedia.org/wikipedia/commons/thumb/a/a4/Samsung_Galaxy_Buds.jpg/960px-Samsung_Galaxy_Buds.jpg"),
        Map.entry("apple-watch-series", "https://thumb.wikimedia.org/wikipedia/commons/thumb/3/36/Apple_Watch_Series_7_Black_45mm.jpg/960px-Apple_Watch_Series_7_Black_45mm.jpg"),
        Map.entry("adidas-ultraboost", "https://thumb.wikimedia.org/wikipedia/commons/thumb/d/d6/Adidas_Ultra_Boost_2015_model_.jpg/960px-Adidas_Ultra_Boost_2015_model_.jpg"),
        Map.entry("herman-miller-office-chair", "https://thumb.wikimedia.org/wikipedia/commons/thumb/5/53/Aeron_Chair_by_Herman_Miller_(9446986497).jpg/500px-Aeron_Chair_by_Herman_Miller_(9446986497).jpg"),
        Map.entry("asus-vivobook", "https://thumb.wikimedia.org/wikipedia/commons/thumb/d/db/Asus_vivobook.jpg/330px-Asus_vivobook.jpg")
    );
    private static final java.util.Set<String> LEGACY_PHOTO_IDS = java.util.Set.of(
        "photo-1505740420928-5e560c06d30e",
        "photo-1484704849700-f032a568e944",
        "photo-1546435770-a3e426bf472b",
        "photo-1606220945770-b5b6c2c55bf1",
        "photo-1590658268037-6bf12165a8df",
        "photo-1600294037681-c80b4cb5b434",
        "photo-1511707171634-5f897ff02aa9",
        "photo-1598327105666-5b89351f4f6",
        "photo-1496181133206-80ce9b88a853",
        "photo-1517336714731-489689fd1ca8",
        "photo-1587829741301-dc798b83add3",
        "photo-1595225476474-87563907a212",
        "photo-1541140532154-b024d705b90a",
        "photo-1542291026-7eec264c27ff",
        "photo-1553062407-98eeb64c6a62",
        "photo-1571781926291-c477ebfd024b",
        "photo-1585515320310-259814833e62",
        "photo-1517842645767-c639042777db",
        "photo-1549317661-bd32c8ce0db2",
        "photo-1583337130417-3346a1be7dee",
        "photo-1527814050087-3793815479db",
        "photo-1563297007-0686b7003af7",
        "photo-1589003077984-894e133dabab",
        "photo-1516035069371-29a1b244cc32",
        "photo-1527443224154-c4a3942d3acf",
        "photo-1546868871-7041f2a55e12",
        "photo-1556911220-bff31c812dba",
        "photo-1495474472287-4d71bcdd2085",
        "photo-1536304993881-ff6e9eefa2a6",
        "photo-1447933601403-0c6688de566e",
        "photo-1544787219-7f47ccb76574",
        "photo-1521572163474-6864f9cf17ab",
        "photo-1542272604-787c3835535d",
        "photo-1556821840-3a63f95609a7",
        "photo-1598440947619-2c35fc9aa908",
        "photo-1556228720-195a672e8a03",
        "photo-1552674605-db6ffd4facb5",
        "photo-1544367567-0f2fcb009e0b",
        "photo-1565026057447-bc90a52d39d9",
        "photo-1436491865332-7a61a109cc05",
        "photo-1518455027359-f3f8164ba6b0",
        "photo-1580480055273-228ff5388ef8",
        "photo-1594620302200-9a762244a156",
        "photo-1599669454699-248893623440",
        "photo-1544947950-fa07a98d237f",
        "photo-1455390582262-044cdead277a",
        "photo-1502877338535-766e1452684a",
        "photo-1607860108855-64acf2078ed9",
        "photo-1560807707-8cc77767d783",
        "photo-1518791841217-8f162f1e1131",
        "photo-1531297484001-80022131f5a1",
        "photo-1490481651871-ab68de25d43d",
        "photo-1523275335684-37898b6baf30"
    );
    private static final Map<String, String> TYPE_EXAMPLES = Map.ofEntries(
        Map.entry("Headphones", "bose-quietcomfort"),
        Map.entry("Earbuds", "apple-airpods-pro"),
        Map.entry("Smartphones", "google-pixel"),
        Map.entry("Laptops", "apple-macbook-air"),
        Map.entry("Keyboards", "logitech-mx-keys"),
        Map.entry("Mice", "logitech-mx-master-3s"),
        Map.entry("Cameras", "canon-eos-r50"),
        Map.entry("Smartwatches", "apple-watch-series"),
        Map.entry("Coffee Makers", "delonghi-coffee-maker"),
        Map.entry("Jeans", "levis-501-original"),
        Map.entry("Running Shoes", "nike-pegasus"),
        Map.entry("Desks", "ikea-bekant-desk"),
        Map.entry("Chairs", "herman-miller-office-chair"),
        Map.entry("Gaming Mice", "logitech-g502-hero")
    );
    static String exampleForType(String type) {
        String slug = TYPE_EXAMPLES.get(type);
        return slug == null ? null : verifiedImage(slug);
    }
    static boolean isLegacySeedPhoto(String image) {
        if (image == null) return false;
        try {
            java.net.URI uri = java.net.URI.create(image);
            return "images.unsplash.com".equalsIgnoreCase(uri.getHost())
                && LEGACY_PHOTO_IDS.contains(uri.getPath().replaceFirst("^/", ""));
        } catch (IllegalArgumentException e) { return false; }
    }
    static String verifiedImage(String slug) {
        return IMAGES.get(slug);
    }
}
