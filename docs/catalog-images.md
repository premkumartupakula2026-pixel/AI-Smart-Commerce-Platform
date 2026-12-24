# Original 24-product spatial catalog

Each original concept product has one SKU, a JPEG render and a corresponding GLB model. All 24 models are built by `scripts/build_spatial_catalog.py` and their thumbnails are rendered from the same meshes. Run the script with Blender 4.3+ from the repository root to regenerate assets and both manifests. Artwork is original to this project. Listings, prices and inventory are illustrative, not manufacturer or retailer information.

The backend migrates the previous catalog by archiving old products and removing obsolete cart and wishlist entries. Historical order/review references and user accounts remain intact. New catalog stock is seeded once and subsequent restarts preserve stock. The frontend matches SKU, name and image path before showing a GLB, falling back to the selected photograph when WebGL is unavailable.

Both backend and frontend need redeployment. All models and images are bundled with the static frontend and require no external storage or image URLs.
