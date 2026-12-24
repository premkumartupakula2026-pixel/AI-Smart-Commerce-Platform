import { Canvas, useThree } from '@react-three/fiber'
import { ContactShadows, OrbitControls, useGLTF } from '@react-three/drei'
import { useEffect, useMemo, useRef, useState } from 'react'
import { catalogImageError } from '../services/productService'
import { Box3, Group, Vector3 } from 'three'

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

function VerifiedModel({ url }: { url: string }) {
  const { scene } = useGLTF(url)
  const object = useMemo(() => {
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
    return result
  }, [scene])
  return <primitive object={object} dispose={null} />
}

function Scene({ type, autoRotate, onContextLoss, modelUrl }: { type: Product3DType; autoRotate: boolean; onContextLoss: () => void; modelUrl?: string }) {
  const modelRef = useRef<Group>(null)
  const gl = useThree(state => state.gl)
  useEffect(() => {
    const lost = (event: Event) => { event.preventDefault(); onContextLoss() }
    gl.domElement.addEventListener('webglcontextlost', lost)
    return () => gl.domElement.removeEventListener('webglcontextlost', lost)
  }, [gl, onContextLoss])
  return <>
    <ambientLight intensity={1.4} />
    <directionalLight position={[4, 6, 5]} intensity={2.2} castShadow />
    <group ref={modelRef}>
      {modelUrl ? <VerifiedModel url={modelUrl} /> : <>
      {type === 'laptop' && <LaptopModel />}
      {type === 'smartphone' && <SmartphoneModel />}
      {type === 'sofa' && <SofaModel />}
      {type === 'chair' && <ChairModel />}
      {type === 'headphones' && <HeadphonesModel />}
      </>}
    </group>
    <ContactShadows position={[0, -1.25, 0]} opacity={0.35} scale={7} blur={2.5} />
    <OrbitControls makeDefault autoRotate={autoRotate} autoRotateSpeed={1.2} enablePan={false} minDistance={4} maxDistance={9} />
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
  const [autoRotate, setAutoRotate] = useState(true)
  const [cameraReset, setCameraReset] = useState(0)

  const [zoom, setZoom] = useState(1)
  if (!supported) {
    return <div className="three-fallback"><img src={fallbackImage} onError={catalogImageError} alt="Product catalog image" /><p>Interactive 3D is unavailable in this browser. Showing the catalog image instead.</p></div>
  }

  return <div className="product-3d-viewer">
    <div className="three-canvas"><Canvas key={`${cameraReset}-${zoom}`} shadows camera={{ position: [4.5 / zoom, 3.2 / zoom, 5.5 / zoom], fov: 38 }} dpr={[1, 1.5]} fallback={<p>WebGL 2 rendering is unavailable.</p>}>
      <Scene type={type} modelUrl={modelUrl} autoRotate={autoRotate} onContextLoss={() => setSupported(false)} />
    </Canvas></div>
    <div className="three-controls">
      <button type="button" onClick={() => setAutoRotate((value) => !value)}>{autoRotate ? 'Pause rotation' : 'Start rotation'}</button>
      <button type="button" onClick={() => { setZoom(1); setCameraReset(value => value + 1) }}>Reset camera</button>
      <button type="button" onClick={() => setZoom(value => Math.min(1.5, value + 0.1))} disabled={zoom >= 1.5}>Zoom in</button>
      <button type="button" onClick={() => setZoom(value => Math.max(0.8, value - 0.1))} disabled={zoom <= 0.8}>Zoom out</button>
    </div>
    <p className="route-description">{modelUrl ? 'SKU-matched 3D asset. Source: ' + (modelAttribution || 'catalog model') : 'Interactive product-type model. Appearance and dimensions are illustrative, not the exact manufacturer model.'}</p>
  </div>
}
