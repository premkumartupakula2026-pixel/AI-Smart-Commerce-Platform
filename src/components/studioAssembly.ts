import { MathUtils } from 'three'
import configurations from './spatialParts.json'

type Part = { label: string; nodes: string[]; offset: number[] }
type Assembly = { finishMaterial: string; parts: Part[] }
const catalog = configurations as Record<string, Assembly>

export function getAssembly(url?: string) { return url ? catalog[url] : undefined }
export type MotionMode = 'assemble' | 'explode' | 'showcase'
export type Finish = 'original' | 'graphite' | 'ivory' | 'sage' | 'coral'
export const studioFinishes: { key: Finish; label: string; color?: string }[] = [
  { key: 'original', label: 'Original' },
  { key: 'graphite', label: 'Graphite', color: '#30383e' },
  { key: 'ivory', label: 'Ivory', color: '#e5dac2' },
  { key: 'sage', label: 'Sage', color: '#74978a' },
  { key: 'coral', label: 'Coral', color: '#dc695a' },
]

/** A reversible 6-second showcase: hold, separate, hold, reassemble, hold. */
export function showcaseTarget(seconds: number) {
  const time = seconds % 6
  if (time < .65) return 0
  if (time < 2.15) return MathUtils.smoothstep(time, .65, 2.15)
  if (time < 3.35) return 1
  if (time < 4.95) return 1 - MathUtils.smoothstep(time, 3.35, 4.95)
  return 0
}

