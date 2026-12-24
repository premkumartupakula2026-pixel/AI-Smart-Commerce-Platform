import { useEffect, useRef, useState, type PointerEvent } from 'react'
import { MathUtils, PerspectiveCamera, Scene } from 'three'
import { CSS3DObject, CSS3DRenderer } from 'three/examples/jsm/renderers/CSS3DRenderer.js'
import { catalogImageError } from '../services/productService'

type View = { yaw: number; pitch: number; zoom: number }
const initialView: View = { yaw: 0, pitch: 0, zoom: 1 }
const clamp = MathUtils.clamp

/**
 * A catalog photograph in an actual Three.js perspective scene. CSS3D uses
 * the original HTML image, so external image hosts do not need GPU texture CORS.
 * The camera never exposes invented rear/side surfaces of a product.
 */
export default function ProductPhoto3D({ image, name }: { image: string; name: string }) {
  const mount = useRef<HTMLDivElement>(null)
  const runtime = useRef<{ renderer: CSS3DRenderer; scene: Scene; camera: PerspectiveCamera; photo: CSS3DObject } | null>(null)
  const drag = useRef<{ x: number; y: number; yaw: number; pitch: number } | null>(null)
  const [view, setView] = useState<View>(initialView)

  useEffect(() => {
    const host = mount.current
    if (!host) return
    const scene = new Scene()
    const camera = new PerspectiveCamera(45, 1, 1, 10000)
    const renderer = new CSS3DRenderer()
    renderer.domElement.className = 'catalog-photo-renderer'
    const frame = document.createElement('div')
    frame.className = 'catalog-photo-frame'
    const img = document.createElement('img')
    img.alt = name + ' catalog photograph'
    img.src = image
    img.draggable = false
    img.onerror = () => catalogImageError({ currentTarget: img })
    frame.appendChild(img)
    const photo = new CSS3DObject(frame)
    scene.add(photo)
    host.appendChild(renderer.domElement)
    runtime.current = { renderer, scene, camera, photo }

    function resize() {
      if (!host) return
      const width = host.clientWidth
      const height = host.clientHeight
      if (!width || !height) return
      renderer.setSize(width, height)
      camera.aspect = width / height
      camera.position.set(0, 0, height / (2 * Math.tan(MathUtils.degToRad(camera.fov / 2))))
      camera.updateProjectionMatrix()
      frame.style.width = Math.round(width * 0.78) + 'px'
      frame.style.height = Math.round(height * 0.78) + 'px'
      renderer.render(scene, camera)
    }
    const observer = new ResizeObserver(resize)
    observer.observe(host)
    resize()
    return () => {
      observer.disconnect()
      img.onerror = null
      photo.removeFromParent()
      renderer.domElement.remove()
      runtime.current = null
    }
  }, [image, name])

  useEffect(() => {
    const current = runtime.current
    if (!current) return
    current.photo.rotation.set(MathUtils.degToRad(view.pitch), MathUtils.degToRad(view.yaw), 0)
    current.photo.scale.setScalar(view.zoom)
    current.renderer.render(current.scene, current.camera)
  }, [view, image, name])

  function startDrag(event: PointerEvent<HTMLDivElement>) {
    if (event.button !== 0) return
    drag.current = { x: event.clientX, y: event.clientY, yaw: view.yaw, pitch: view.pitch }
    event.currentTarget.setPointerCapture(event.pointerId)
  }
  function moveDrag(event: PointerEvent<HTMLDivElement>) {
    const start = drag.current
    if (!start) return
    setView(current => ({ ...current, yaw: clamp(start.yaw + (event.clientX - start.x) * 0.25, -50, 50),
      pitch: clamp(start.pitch - (event.clientY - start.y) * 0.2, -30, 30) }))
  }
  function nudge(yaw: number, pitch: number) {
    setView(current => ({ ...current, yaw: clamp(current.yaw + yaw, -50, 50), pitch: clamp(current.pitch + pitch, -30, 30) }))
  }
  function zoomBy(delta: number) {
    setView(current => ({ ...current, zoom: clamp(Number((current.zoom + delta).toFixed(2)), 0.75, 1.3) }))
  }

  return <section className="catalog-photo-preview" aria-label="3D catalog photo preview">
    <div ref={mount} className="catalog-photo-stage" data-yaw={view.yaw} data-pitch={view.pitch} data-zoom={view.zoom}
      onPointerDown={startDrag} onPointerMove={moveDrag} onPointerUp={() => { drag.current = null }}
      onPointerCancel={() => { drag.current = null }} onLostPointerCapture={() => { drag.current = null }} />
    <div className="three-controls catalog-photo-controls">
      <button type="button" onClick={() => nudge(-15, 0)} aria-label="Rotate photo left">←</button>
      <button type="button" onClick={() => nudge(15, 0)} aria-label="Rotate photo right">→</button>
      <button type="button" onClick={() => nudge(0, 10)} aria-label="Tilt photo up">↑</button>
      <button type="button" onClick={() => nudge(0, -10)} aria-label="Tilt photo down">↓</button>
      <button type="button" onClick={() => zoomBy(0.1)} disabled={view.zoom >= 1.3}>Zoom in</button>
      <button type="button" onClick={() => zoomBy(-0.1)} disabled={view.zoom <= 0.75}>Zoom out</button>
      <button type="button" onClick={() => setView(initialView)}>Reset</button>
    </div>
    <p className="catalog-photo-caption">Drag to tilt the same catalog photo in 3D space. This is a photo preview, not a full 360° product model.</p>
  </section>
}
