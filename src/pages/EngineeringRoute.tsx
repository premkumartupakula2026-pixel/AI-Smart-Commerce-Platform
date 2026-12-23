import { lazy, Suspense } from 'react'
const EngineeringPage = lazy(() => import('./EngineeringPage').then(module => ({ default: module.EngineeringPage })))
export default function EngineeringRoute() {
  return <Suspense fallback={<p>Loading engineering lab…</p>}><EngineeringPage /></Suspense>
}
