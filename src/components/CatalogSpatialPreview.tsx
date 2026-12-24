import { Component, lazy, Suspense, type ReactNode } from 'react'
import { catalogImageError, type Product } from '../services/productService'
import { verifiedProductModel } from './productModels'
import SpatialPreview from './SpatialPreview'
import { supported3DType } from './spatialTypes'

const Photo3D = lazy(() => import('./ProductPhoto3D'))

class CatalogPreviewBoundary extends Component<{ fallback: ReactNode; children: ReactNode }, { failed: boolean }> {
  state = { failed: false }
  static getDerivedStateFromError() { return { failed: true } }
  render() { return this.state.failed ? this.props.fallback : this.props.children }
}

export default function CatalogSpatialPreview({ product }: { product: Product }) {
  const model = verifiedProductModel(product)
  const fallback = <div className="three-fallback"><img src={product.image} onError={catalogImageError} alt={product.name + ' catalog photograph'} /><p role="status">Preview unavailable. Showing the selected product photo.</p></div>
  const photo = <CatalogPreviewBoundary key={product.image} fallback={fallback}><Suspense fallback={<p role="status">Loading catalog photo preview…</p>}><Photo3D image={product.image} name={product.name} /></Suspense></CatalogPreviewBoundary>
  // Never substitute a generic type model on the actual product page.
  if (!model) return photo
  return <SpatialPreview type={supported3DType(product.category, product.productType || '', product.name) ?? 'chair'}
    fallbackImage={product.image} modelUrl={model.path} modelAttribution={model.attribution} />
}
