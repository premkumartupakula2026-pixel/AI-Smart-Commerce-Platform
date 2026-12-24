import type { Product } from '../services/productService'

type VerifiedModel = { name: string; image: string; path: string; attribution: string }

/** Only register licensed GLB assets that match the exact SKU, model and photo.
 * Place assets in public/models. Never assign a category model to a branded SKU.
 */
const verifiedModels: Record<string, VerifiedModel> = {
  // Add reviewed product-specific assets here, keyed by their exact catalog SKU.
}

export function verifiedProductModel(product: Pick<Product, 'sku' | 'name' | 'image'>): VerifiedModel | undefined {
  if (!product.sku || !Object.hasOwn(verifiedModels, product.sku)) return undefined
  const model = verifiedModels[product.sku]
  return model.name === product.name && model.image === product.image &&
    /^\/models\/[a-zA-Z0-9_-]+\.glb$/.test(model.path) && model.attribution.trim()
    ? model : undefined
}
