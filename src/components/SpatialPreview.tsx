import { Component, lazy, Suspense, type ReactNode } from 'react'
import { catalogImageError } from '../services/productService'
import type { Product3DType } from './Product3DViewer'

const Viewer = lazy(() => import('./Product3DViewer'))

class ViewerBoundary extends Component<{ fallback: ReactNode; children: ReactNode }, { failed: boolean }> {
  state = { failed: false }
  static getDerivedStateFromError() { return { failed: true } }
  render() { return this.state.failed ? this.props.fallback : this.props.children }
}

export default function SpatialPreview({ type, fallbackImage, modelUrl, modelAttribution }: { type: Product3DType; fallbackImage: string; modelUrl?: string; modelAttribution?: string }) {
  const fallback = <div className="three-fallback"><img src={fallbackImage} onError={catalogImageError} alt="Product catalog image" /><p role="status">3D could not start. Showing the catalog image instead.</p></div>
  return <ViewerBoundary key={type + fallbackImage + (modelUrl || "")} fallback={fallback}><Suspense fallback={<p role="status">Loading 3D viewer…</p>}><Viewer type={type} fallbackImage={fallbackImage} modelUrl={modelUrl} modelAttribution={modelAttribution} /></Suspense></ViewerBoundary>
}
