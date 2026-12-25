# Three.js and WebXR

## Implemented 3D Viewer

The product details page lazily loads `src/components/Product3DViewer.tsx`.

The viewer supports procedural demonstration geometry for:

- Laptop
- Smartphone
- Sofa
- Office chair
- Headphones

It provides orbit controls, touch/mouse rotation, zoom, realistic lighting, soft contact shadows, auto rotation, reset camera, responsive sizing, and WebGL capability detection.

## Demo Model Status

Procedural models are representative demonstration models. They are not CAD-accurate models of every matching catalog product. The UI does not claim exact product geometry.

## WebXR Status

The product details page uses `navigator.xr.isSessionSupported('immersive-ar')` where available.

This implementation reports browser support honestly. It does not simulate placement, hit testing, or surface detection and does not claim that an AR session is active unless a real browser implementation is connected.

## Fallback

- Unsupported WebGL: show the product catalog image.
- Unsupported WebXR: show the 3D viewer and HTTPS guidance.
- No active AR session: do not present a fake placement reticle or scale control.


## Exact catalog assets

The 24 ShopSense Studio listings use original GLB files and matching JPEG renders from the same meshes. The catalog detail page uses the matching model in WebGL and WebXR (approximate demonstration scale); the Engineering Lab still includes procedural representative examples. Actual immersive AR requires a compatible mobile browser and device.

## Interactive product studio

All 24 verified catalog GLBs now offer reversible exploded-view and assembly animation, a looping real-time six-second showcase (play/pause/resume), named component groups, original and four optional finish previews, plus existing orbit/zoom/reset controls. The parts are original concept geometry (not manufacturer internals or actual disassembly instructions). Finish previews never change the SKU, image, order or product data. Only material clones are edited, so the shared GLTF cache is not mutated; the original color is restored by Reset studio. AR uses the original assembled GLB. The viewer is lazy loaded and the 3D bundle and models are not downloaded on catalog browsing. No video or extra library is required.
