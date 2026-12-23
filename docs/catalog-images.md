# Catalog data and photographs

The demo seed is **not a real retailer feed**. Generated series names had no corresponding real manufacturer SKUs. They now use the ShopSense Demo brand and plainly fictional sample names for untouched seed records. Demo prices, stock and specifications are illustrative. New seed entries start with zero reviews; existing review history is preserved; unchanged deterministic seed-only review totals are reset.

## Model-specific photographs

The following sources identify the exact model (or model family where the listing itself is a family). The file URLs use Wikimedia's preview sizes; there is no claim that the pictured color/storage variant is in stock.

| Catalog slug | Source, creator, license |
|---|---|
| apple-airpods-pro | [AirPods Pro 2.jpg](https://commons.wikimedia.org/wiki/File:AirPods_Pro_2.jpg), Aconcagua, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Source dated November 2019; first-generation AirPods Pro. |
| logitech-g502-hero | [G502 Hero.jpg](https://commons.wikimedia.org/wiki/File:G502_Hero.jpg), Spiileer, [CC0](https://creativecommons.org/publicdomain/zero/1.0/) |
| logitech-mx-master-3s | [Logitech MX Master 3S HS03.jpg](https://commons.wikimedia.org/wiki/File:Logitech_MX_Master_3S_HS03.jpg), Hayden Schiff, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |
| canon-eos-r50 | [Canon EOS R50 Black.jpg](https://commons.wikimedia.org/wiki/File:Canon_EOS_R50_Black.jpg), CNEcija12345, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) |
| logitech-mx-keys | [Logitech MX Keys](https://commons.wikimedia.org/wiki/File:Logitech_MX_Keys_YR0073_Wireless_Keyboard.jpg), TaurusEmerald, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) |
| apple-airpods-3rd-gen | [Apple AirPods 3rd Gen](https://commons.wikimedia.org/wiki/File:AirPods_3.jpg), Yovt, [CC0](https://creativecommons.org/publicdomain/zero/1.0/) |
| apple-macbook-air | [Apple MacBook Air (M1 2020 pictured)](https://commons.wikimedia.org/wiki/File:MacBook_Air_.jpg), 令和しゃちょー, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) |
| ikea-bekant-desk | [IKEA BEKANT (sit/stand variant pictured)](https://commons.wikimedia.org/wiki/File:Ikea_Bekant_Sit_Stand_Desk_(19548014198).jpg), Mack Male, [CC BY-SA 2.0](https://creativecommons.org/licenses/by-sa/2.0/) |
| nike-pegasus | [Nike Pegasus (37 pictured)](https://commons.wikimedia.org/wiki/File:Nike_Running_Shoes.jpg), GautamSudhanshu, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) |
| levis-501-original | [Levi’s 501](https://commons.wikimedia.org/wiki/File:Levi%27s_501.jpg), Köttbulleledaren, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) |
| delonghi-coffee-maker | [De’Longhi automatic coffee maker](https://commons.wikimedia.org/wiki/File:DeLonghi_Kaffeevollautomat.jpg), De’Longhi Deutschland GmbH, [CC BY-SA 2.5](https://creativecommons.org/licenses/by-sa/2.5/) |
| bose-quietcomfort | [Bose QuietComfort 35 II (family example)](https://commons.wikimedia.org/wiki/File:Bose_QuietComfort_35_II_Wireless_Headphones.jpg), Carsonjp21, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) |
| google-pixel | [Google Pixel 3a (family example)](https://commons.wikimedia.org/wiki/File:GooglePixel3aAndroid12.jpg), ShadowRobotnikULF, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |
| samsung-galaxy-buds | [Samsung Galaxy Buds 2019](https://commons.wikimedia.org/wiki/File:Samsung_Galaxy_Buds.jpg), Kskhh, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) |
| apple-watch-series | [Apple Watch Series 7 (family example)](https://commons.wikimedia.org/wiki/File:Apple_Watch_Series_7_Black_45mm.jpg), Luther King School Photos, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) |
| adidas-ultraboost | [Adidas Ultraboost 2015 (family example)](https://commons.wikimedia.org/wiki/File:Adidas_Ultra_Boost_2015_model_.jpg), Wet Af, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) |
| herman-miller-office-chair | [Herman Miller Aeron chair (family example)](https://commons.wikimedia.org/wiki/File:Aeron_Chair_by_Herman_Miller_(9446986497).jpg), Cubicle Sherpa, [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/) |
| asus-vivobook | [ASUS VivoBook (family example)](https://commons.wikimedia.org/wiki/File:Asus_vivobook.jpg), JIYAJOJU, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) |

Images are externally hosted and may be unavailable if the host changes the URL. The browser falls back to an explicitly labeled missing-image graphic. A model's image is not proof of verified price, material or commercial availability.

## Migration

- Existing generated products are found by slug rather than unstable iteration-dependent SKU.
- Existing photos are updated only when the stored seed name, slug and old image match the known seed record. Administrator replacements are retained. This is deliberately conservative.
- Existing stock, prices and IDs are preserved; new seed items have stable generated SKUs.
- Product type previews reflect available catalog photos; zero, one or two is valid. No synthetic requirement for three distinct photos.
- Existing database records with manual edits or duplicate/legacy slugs need a review. Back up the production database before deploying. Do not delete order-linked rows.
- To complete the photo catalog, procure legitimate supplier product data and licensed product photos, match exact model/variant by GTIN/SKU, review and add through the admin product form. Do not reintroduce arbitrary stock photography.

Category banners and the hero are representative lifestyle photography, not individual SKU photos.

## Product-type examples

Fourteen product types now have representative photographs for the plainly fictional demo listings only. These products have the `illustrative-image` tag; they do not represent a manufacturer's exact SKU. Unknown types continue to show the missing-image graphic. The current seed repairs known legacy stock-photo URLs even when their crop parameters differ, and updates missing images on previously migrated seed rows. Custom administrator photos, prices, stock and all existing product IDs are retained. Photos for model families identify the depicted variant in the credits.
