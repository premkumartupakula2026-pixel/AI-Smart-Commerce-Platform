import type { Product3DType } from './Product3DViewer'

export function supported3DType(_category: string, productType: string, name: string): Product3DType | null {
  // Product type has priority; do not infer a phone model for headphones or phone accessories.
  const classify = (value: string): Product3DType | null => {
    const text = value.toLowerCase()
    if (/headphones?|headsets?|earbuds?|earphones?/.test(text)) return 'headphones'
    if (/laptops?|notebooks?|macbook/.test(text)) return 'laptop'
    if (/sofas?|couches?/.test(text)) return 'sofa'
    if (/chairs?/.test(text)) return 'chair'
    if (/\b(?:smartphones?|mobile phones?|phones?|iphone)\b/.test(text) && !/case|cover|charger|accessory|accessories|holder|mount/.test(text)) return 'smartphone'
    return null
  }
  return productType.trim() ? classify(productType) : classify(name)
}
