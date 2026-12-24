import type { Product } from '../services/productService'
import catalog from './spatialCatalog.json'

type VerifiedModel = { name: string; image: string; path: string; attribution: string }
const verifiedModels: Record<string, VerifiedModel> = Object.fromEntries(catalog.map(row => [row.sku, {
  name: row.name, image: row.image, path: row.model, attribution: 'Original ShopSense Studio model; catalog image rendered from this same mesh.'
}]))
export function verifiedProductModel(product: Pick<Product, 'sku' | 'name' | 'image'>): VerifiedModel | undefined {
  if (!product.sku || !Object.hasOwn(verifiedModels, product.sku)) return undefined
  const model = verifiedModels[product.sku]
  return model.name === product.name && model.image === product.image &&
    /^\/models\/[a-zA-Z0-9_-]+\.glb$/.test(model.path) ? model : undefined
}
