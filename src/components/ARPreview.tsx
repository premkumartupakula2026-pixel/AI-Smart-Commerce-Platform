import { useEffect, useRef, useState } from 'react'
import * as THREE from 'three'

export default function ARPreview() {
  const [status, setStatus] = useState('Place a generic chair on a detected surface.')
  const [active, setActive] = useState(false)
  const sessionRef = useRef<XRSession | null>(null)
  const mounted = useRef(false)

  useEffect(() => {
    mounted.current = true
    return () => { mounted.current = false; void sessionRef.current?.end().catch(() => undefined) }
  }, [])

  async function start() {
    if (sessionRef.current) return
    if (!navigator.xr || !window.isSecureContext) { setStatus('WebXR requires a compatible browser and secure context.'); return }
    setActive(true)
    let renderer: THREE.WebGLRenderer | undefined
    let session: XRSession | undefined
    let hitSource: XRHitTestSource | undefined
    const scene = new THREE.Scene()
    const camera = new THREE.PerspectiveCamera()
    const chair = new THREE.Group()
    const material = new THREE.MeshStandardMaterial({ color: 0x26755d, roughness: 0.75 })
    const meshes: THREE.Mesh[] = []
    function box(x: number, y: number, z: number, w: number, h: number, d: number) {
      const mesh = new THREE.Mesh(new THREE.BoxGeometry(w, h, d), material)
      mesh.position.set(x, y, z); chair.add(mesh); meshes.push(mesh)
    }
    box(0, 0.45, 0, 0.5, 0.07, 0.5)
    box(0, 0.7, -0.22, 0.5, 0.5, 0.06)
    for (const x of [-0.19, 0.19]) for (const z of [-0.19, 0.19]) box(x, 0.2, z, 0.05, 0.4, 0.05)
    chair.visible = false; scene.add(chair)
    scene.add(new THREE.HemisphereLight(0xffffff, 0x777777, 2.5))
    const reticle = new THREE.Mesh(new THREE.RingGeometry(0.08, 0.1, 32).rotateX(-Math.PI / 2), new THREE.MeshBasicMaterial({ color: 0xffffff }))
    reticle.matrixAutoUpdate = false; reticle.visible = false; scene.add(reticle)
    let disposed = false
    const cleanup = () => {
      if (disposed) return
      disposed = true
      hitSource?.cancel()
      renderer?.setAnimationLoop(null)
      renderer?.dispose()
      material.dispose(); meshes.forEach(mesh => mesh.geometry.dispose())
      reticle.geometry.dispose(); reticle.material.dispose()
      sessionRef.current = null
      if (mounted.current) setActive(false)
    }
    try {
      // requestSession must happen in the user gesture, before awaiting other work.
      session = await navigator.xr.requestSession('immersive-ar', { requiredFeatures: ['hit-test'] })
      if (!mounted.current) { await session.end(); cleanup(); return }
      sessionRef.current = session
      session.addEventListener('end', cleanup, { once: true })
      renderer = new THREE.WebGLRenderer({ alpha: true, antialias: true })
      renderer.xr.enabled = true
      renderer.xr.setReferenceSpaceType('local')
      await renderer.xr.setSession(session)
      const viewerSpace = await session.requestReferenceSpace('viewer')
      hitSource = await session.requestHitTestSource?.({ space: viewerSpace })
      if (!hitSource) throw new Error('Surface hit testing unavailable')
      session.addEventListener('select', () => {
        if (reticle.visible) { chair.position.setFromMatrixPosition(reticle.matrix); chair.visible = true }
      })
      renderer.setAnimationLoop((_time, frame) => {
        const reference = renderer?.xr.getReferenceSpace()
        if (!reference || !frame || !hitSource) return
        const hit = frame.getHitTestResults(hitSource)[0]
        const pose = hit?.getPose(reference)
        reticle.visible = Boolean(pose)
        if (pose) reticle.matrix.fromArray(pose.transform.matrix)
        renderer?.render(scene, camera)
      })
      if (mounted.current) setStatus('Scan a floor, then tap the surface marker to place the demo chair.')
    } catch {
      if (session) await session.end().catch(() => undefined)
      cleanup()
      if (mounted.current) setStatus('Immersive AR or surface detection could not start on this device.')
    }
  }

  return <div><p role="status">{status}</p><button className="dark-button" disabled={active} onClick={() => void start()}>Start immersive AR</button>{active && <button type="button" onClick={() => void sessionRef.current?.end()}>End AR</button>}</div>
}
