import { useGLTF } from '@react-three/drei'
import { useFrame, useThree } from '@react-three/fiber'
import { useEffect, useMemo, useRef } from 'react'
import { Box3, Color, Group, MathUtils, Mesh, MeshStandardMaterial, PropertyBinding, Vector3 } from 'three'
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

export default function StudioModel({ url, mode, paused, finish, zoom, onProgress }:
  { url: string; mode: MotionMode; paused: boolean; finish: Finish; zoom: number; onProgress: (amount: number, parts: number) => void }) {
  const { scene } = useGLTF(url)
  const camera = useThree(state => state.camera)
  const assembly = getAssembly(url)
  const elapsed = useRef(0)
  const progress = useRef(0)
  const previousMode = useRef<MotionMode>(mode)

  const model = useMemo(() => {
    const clone = scene.clone(true)
    clone.updateMatrixWorld(true)
    const bounds = new Box3().setFromObject(clone)
    const size = bounds.getSize(new Vector3())
    const extent = Math.max(size.x, size.y, size.z)
    if (!Number.isFinite(extent) || extent <= 0) throw new Error('Invalid model dimensions')
    const center = bounds.getCenter(new Vector3())
    const result = new Group()
    clone.position.sub(center)
    result.add(clone)
    result.scale.setScalar(3 / extent)

    // Clone only materials; geometries and cached GLTF remain untouched.
    const materials = new Map<MeshStandardMaterial, MeshStandardMaterial>()
    const editable: { material: MeshStandardMaterial; original: Color }[] = []
    clone.traverse(object => {
      if (!(object instanceof Mesh)) return
      object.castShadow = true
      object.receiveShadow = true
      const copyMaterial = (m: MeshStandardMaterial) => {
        let copied = materials.get(m)
        if (!copied) {
          copied = m.clone()
          materials.set(m, copied)
          if (copied.name === assembly?.finishMaterial && copied.color) {
            editable.push({ material: copied, original: copied.color.clone() })
          }
        }
        return copied
      }
      object.material = Array.isArray(object.material) ? object.material.map(copyMaterial) : copyMaterial(object.material)
    })

    const parts: { group: Group; displacement: Vector3 }[] = []
    if (assembly) {
      const roots = new Map(clone.children.map(child => [child.name, child]))
      const used = new Set<string>()
      for (const part of assembly.parts) {
        const group = new Group()
        group.name = part.label
        clone.add(group)
        for (const name of part.nodes) {
          const safeName = PropertyBinding.sanitizeNodeName(name)
          const node = roots.get(safeName) ?? roots.get(name)
          if (!node || used.has(node.uuid)) throw new Error('Assembly manifest does not match GLB: ' + name)
          used.add(node.uuid)
          // Original GLB nodes are direct scene children. Identity group preserves all local matrices.
          group.add(node)
        }
        const displacement = new Vector3(...(part.offset as [number, number, number])).multiplyScalar(extent / 3)
        parts.push({ group, displacement })
      }
      if (used.size !== roots.size) throw new Error('Assembly manifest is incomplete')
    }
    return { result, parts, materials, editable }
  }, [scene, assembly])

  useEffect(() => {
    const color = studioFinishes.find(choice => choice.key === finish)?.color
    for (const { material, original } of model.editable) {
      if (color) material.color.set(color)
      else material.color.copy(original)
    }
  }, [model, finish])

  useEffect(() => () => { for (const material of model.materials.values()) material.dispose() }, [model])

  useFrame((_, rawDelta) => {
    const dt = Math.min(rawDelta, .1)
    if (previousMode.current !== mode) {
      elapsed.current = 0
      previousMode.current = mode
    }
    if (!paused) {
      elapsed.current += dt
      const target = mode === 'showcase' ? showcaseTarget(elapsed.current) : mode === 'explode' ? 1 : 0
      let next = MathUtils.damp(progress.current, target, 6.5, dt)
      if (Math.abs(target - next) < .002) next = target
      progress.current = next
    }
    const amount = progress.current
    for (const { group, displacement } of model.parts) group.position.copy(displacement).multiplyScalar(amount)
    // Widen framing as parts separate, without resetting the user's orbit or zoom.
    const effectiveZoom = zoom * (1 - amount * .20)
    if (Math.abs(camera.zoom - effectiveZoom) > .001) {
      camera.zoom = effectiveZoom
      camera.updateProjectionMatrix()
    }
    onProgress(amount, model.parts.length)
  })

  return <primitive object={model.result} dispose={null} />
}
