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

Images are externally hosted and may be unavailable if the host changes the URL. The browser falls back to an explicitly labeled missing-image graphic. A model's image is not proof of verified price, material or commercial availability.

## Migration

- Existing generated products are found by slug rather than unstable iteration-dependent SKU.
- Existing photos are updated only when the stored seed name, slug and old image match the known seed record. Administrator replacements are retained. This is deliberately conservative.
- Existing stock, prices and IDs are preserved; new seed items have stable generated SKUs.
- Product type previews reflect available catalog photos; zero, one or two is valid. No synthetic requirement for three distinct photos.
- Existing database records with manual edits or duplicate/legacy slugs need a review. Back up the production database before deploying. Do not delete order-linked rows.
- To complete the photo catalog, procure legitimate supplier product data and licensed product photos, match exact model/variant by GTIN/SKU, review and add through the admin product form. Do not reintroduce arbitrary stock photography.

Category banners and the hero are representative lifestyle photography, not individual SKU photos.
