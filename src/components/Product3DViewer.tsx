import { Canvas, useFrame, useThree } from '@react-three/fiber'
import { ContactShadows, OrbitControls } from '@react-three/drei'
import { useCallback, useEffect, useRef, useState, type CSSProperties } from 'react'
import { catalogImageError } from '../services/productService'
import StudioModel from './StudioModel'
import { getAssembly, studioFinishes, type MotionMode, type Finish } from './studioAssembly'

export type Product3DType = 'laptop' | 'smartphone' | 'sofa' | 'chair' | 'headphones'

function LaptopModel() {
  return <group position={[0, -0.05, 0]}>
    <mesh position={[0, -0.38, 0]} castShadow><boxGeometry args={[3.2, 0.12, 2]} /><meshStandardMaterial color="#9aa1a8" metalness={0.55} roughness={0.28} /></mesh>
    <mesh position={[0, 0.65, -0.82]} rotation={[-0.12, 0, 0]} castShadow><boxGeometry args={[3.2, 1.9, 0.12]} /><meshStandardMaterial color="#737a82" metalness={0.4} roughness={0.3} /></mesh>
    <mesh position={[0, 0.68, -0.744]} rotation={[-0.12, 0, 0]}><planeGeometry args={[2.85, 1.55]} /><meshStandardMaterial color="#17252d" roughness={0.2} /></mesh>
  </group>
}

function SmartphoneModel() {
  return <group>
    <mesh castShadow><boxGeometry args={[1.45, 2.8, 0.16]} /><meshStandardMaterial color="#8e959b" metalness={0.5} roughness={0.22} /></mesh>
    <mesh position={[0, 0, 0.09]}><planeGeometry args={[1.25, 2.58]} /><meshStandardMaterial color="#16252e" roughness={0.15} /></mesh>
    <mesh position={[-0.42, 1.02, 0.13]}><circleGeometry args={[0.13, 24]} /><meshStandardMaterial color="#20272a" /></mesh>
  </group>
}

function SofaModel() {
  return <group position={[0, -0.2, 0]}>
    <mesh position={[0, 0.3, 0]} castShadow><boxGeometry args={[3.4, 0.8, 1.35]} /><meshStandardMaterial color="#6b7d72" roughness={0.78} /></mesh>
    <mesh position={[0, 1.05, -0.58]} castShadow><boxGeometry args={[3.4, 1.5, 0.32]} /><meshStandardMaterial color="#788a7e" roughness={0.82} /></mesh>
    <mesh position={[-1.55, 0.68, 0]} castShadow><boxGeometry args={[0.32, 1.15, 1.35]} /><meshStandardMaterial color="#607166" roughness={0.82} /></mesh>
    <mesh position={[1.55, 0.68, 0]} castShadow><boxGeometry args={[0.32, 1.15, 1.35]} /><meshStandardMaterial color="#607166" roughness={0.82} /></mesh>
  </group>
}

function ChairModel() {
  return <group position={[0, -0.2, 0]}>
    <mesh position={[0, 0.25, 0]} castShadow><boxGeometry args={[1.8, 0.22, 1.8]} /><meshStandardMaterial color="#b68a5e" roughness={0.7} /></mesh>
    <mesh position={[0, 1.25, -0.72]} castShadow><boxGeometry args={[1.8, 1.8, 0.22]} /><meshStandardMaterial color="#9e7650" roughness={0.72} /></mesh>
    {[-0.7, 0.7].flatMap((x) => [-0.7, 0.7].map((z) => <mesh key={`${x}-${z}`} position={[x, -0.55, z]} castShadow><cylinderGeometry args={[0.07, 0.09, 1.5, 12]} /><meshStandardMaterial color="#4a3b31" /></mesh>))}
  </group>
}

function HeadphonesModel() {
  return <group>
    <mesh rotation={[0, 0, 0]} castShadow><torusGeometry args={[1.35, 0.11, 16, 48, Math.PI]} /><meshStandardMaterial color="#292d31" roughness={0.3} /></mesh>
    {[-1.28, 1.28].map((x) => <group key={x} position={[x, -0.65, 0]}>
      <mesh castShadow><boxGeometry args={[0.48, 0.95, 0.38]} /><meshStandardMaterial color="#34383d" roughness={0.25} /></mesh>
      <mesh position={[x < 0 ? 0.17 : -0.17, 0, 0]}><boxGeometry args={[0.12, 0.7, 0.42]} /><meshStandardMaterial color="#202326" /></mesh>
    </group>)}
  </group>
}

function Scene({ type, autoRotate, onContextLoss, modelUrl, mode, paused, finish, zoom, onProgress }: {
  type: Product3DType; autoRotate: boolean; onContextLoss: () => void; modelUrl?: string
  mode: MotionMode; paused: boolean; finish: Finish; zoom: number; onProgress: (amount: number, parts: number) => void
}) {
  const gl = useThree(state => state.gl)
  useEffect(() => {
    const lost = (event: Event) => { event.preventDefault(); onContextLoss() }
    gl.domElement.addEventListener('webglcontextlost', lost)
    return () => gl.domElement.removeEventListener('webglcontextlost', lost)
  }, [gl, onContextLoss])
  useFrame(({ camera }) => {
    if (!modelUrl && Math.abs(camera.zoom - zoom) > .001) { camera.zoom = zoom; camera.updateProjectionMatrix() }
  })
  return <>
    <color attach="background" args={['#ede9e0']} />
    <hemisphereLight args={['#fff4e2', '#9bafbb', 1.35]} />
    <directionalLight position={[-4, 6, 5]} color="#fff1de" intensity={2.2} />
    <directionalLight position={[5, 3, -3]} color="#dae9ff" intensity={1.2} />
    <group>
      {modelUrl ? <StudioModel url={modelUrl} mode={mode} paused={paused} finish={finish} zoom={zoom} onProgress={onProgress} /> : <>
      {type === 'laptop' && <LaptopModel />}
      {type === 'smartphone' && <SmartphoneModel />}
      {type === 'sofa' && <SofaModel />}
      {type === 'chair' && <ChairModel />}
      {type === 'headphones' && <HeadphonesModel />}
      </>}
    </group>
    <ContactShadows position={[0, -2.0, 0]} opacity={0.23} scale={9} blur={3} resolution={128} />
    <OrbitControls makeDefault autoRotate={autoRotate && !paused} autoRotateSpeed={1.2} enablePan={false} minDistance={4} maxDistance={12} />
  </>
}

function canUseWebGL() {
  try {
    const canvas = document.createElement('canvas')
    const context = canvas.getContext('webgl2')
    const supported = Boolean(context)
    context?.getExtension('WEBGL_lose_context')?.loseContext()
    return supported
  } catch {
    return false
  }
}

export default function Product3DViewer({ type, fallbackImage, modelUrl, modelAttribution }: { type: Product3DType; fallbackImage: string; modelUrl?: string; modelAttribution?: string }) {
  const [supported, setSupported] = useState(() => canUseWebGL())
  const [autoRotate, setAutoRotate] = useState(() => !window.matchMedia('(prefers-reduced-motion: reduce)').matches)
  const [cameraReset, setCameraReset] = useState(0)
  const [mode, setMode] = useState<MotionMode>('assemble')
  const [paused, setPaused] = useState(false)
  const [finish, setFinish] = useState<Finish>('original')
  const [zoom, setZoom] = useState(1)
  const meter = useRef<HTMLProgressElement>(null)
  const assembly = getAssembly(modelUrl)
  const onContextLoss = useCallback(() => setSupported(false), [])
  const onProgress = useCallback((amount: number, partCount: number) => {
    if (!meter.current) return
    const value = Math.round(amount * 100)
    if (!meter.current.hasAttribute('value') || meter.current.value !== value) meter.current.value = value
    if (meter.current.dataset.partCount !== String(partCount)) meter.current.dataset.partCount = String(partCount)
  }, [])
  const start = (next: MotionMode) => { setMode(next); setPaused(false) }
  const reset = () => {
    start('assemble'); setFinish('original'); setZoom(1)
    if (meter.current) { meter.current.value = 0; delete meter.current.dataset.partCount }
    setCameraReset(value => value + 1)
  }

  if (!supported) {
    return <div className="three-fallback"><img src={fallbackImage} onError={catalogImageError} alt="Product catalog image" /><p>Interactive 3D is unavailable in this browser. Showing the catalog image instead.</p></div>
  }

  return <div className={'product-3d-viewer' + (assembly ? ' studio-3d-viewer' : '')}>
    {assembly && <div className="studio-viewport-label"><span>Interactive studio</span><span>{assembly.parts.length} component groups</span></div>}
    <div className="three-canvas"><Canvas key={cameraReset} camera={{ position: [5.15, 3.6, 6.6], fov: 38 }} dpr={[1, 1.5]} fallback={<p>WebGL 2 rendering is unavailable.</p>}>
      <Scene type={type} modelUrl={modelUrl} autoRotate={autoRotate} onContextLoss={onContextLoss} mode={mode} paused={paused} finish={finish} zoom={zoom} onProgress={onProgress} />
    </Canvas></div>
    {assembly && <div className="studio-motion-panel">
      <div className="studio-actions">
        <button type="button" aria-pressed={mode === 'explode'} onClick={() => start('explode')}>Explode</button>
        <button type="button" aria-pressed={mode === 'assemble'} onClick={() => start('assemble')}>Assemble</button>
        <button type="button" aria-pressed={mode === 'showcase' && !paused} onClick={() => mode === 'showcase' && !paused ? setPaused(true) : start('showcase')}>{mode === 'showcase' && !paused ? 'Pause animation' : mode === 'showcase' ? 'Resume animation' : 'Play animation'}</button>
      </div>
      <div className="studio-progress"><span>Assembled</span><progress ref={meter} aria-label="Component separation" max={100} /><span>Exploded</span></div>
      <div className="studio-finishes"><span>Finish preview</span><div className="studio-swatches">{studioFinishes.map(choice =>
        <button type="button" key={choice.key} aria-label={choice.label + ' finish'} aria-pressed={finish === choice.key} onClick={() => setFinish(choice.key)}
          title={choice.label} style={{ '--swatch': choice.color || 'linear-gradient(135deg, #ebe3d2 50%, #647a73 50%)' } as CSSProperties}>{choice.key === 'original' ? '↺' : ''}</button>
      )}</div><span className="studio-finish-name">{studioFinishes.find(choice => choice.key === finish)?.label}</span></div>
      <details className="studio-part-list"><summary>Component groups ({assembly.parts.length})</summary><ul>{assembly.parts.map(part => <li key={part.label}>{part.label}</li>)}</ul></details>
    </div>}
    <div className="three-controls">
      <button type="button" onClick={() => setAutoRotate(value => !value)}>{autoRotate ? 'Pause rotation' : 'Start rotation'}</button>
      <button type="button" onClick={reset}>{assembly ? 'Reset studio' : 'Reset camera'}</button>
      <button type="button" onClick={() => setZoom(value => Math.min(1.5, value + .1))} disabled={zoom >= 1.5}>Zoom in</button>
      <button type="button" onClick={() => setZoom(value => Math.max(.8, value - .1))} disabled={zoom <= .8}>Zoom out</button>
    </div>
    <p className="route-description">{modelUrl ? 'SKU-matched 3D asset. ' + (assembly ? 'Concept components and optional finish previews are illustrative; the catalog color and purchase do not change.' : 'Source: ' + (modelAttribution || 'catalog model')) : 'Interactive product-type model. Appearance and dimensions are illustrative, not the exact manufacturer model.'}</p>
  </div>
}
