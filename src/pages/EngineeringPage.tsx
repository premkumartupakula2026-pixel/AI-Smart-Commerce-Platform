import { productHref } from '../services/productService'
import { lazy, Suspense, useEffect, useRef, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import type { Product3DType } from '../components/Product3DViewer'
import { apiUrl, getProducts } from '../services/productService'
import './engineering.css'

import SpatialPreview from '../components/SpatialPreview'
const ARPreview = lazy(() => import('../components/ARPreview'))
const PeerCatalogShare = lazy(() => import('../components/PeerCatalogShare'))
const spatialTypes: Product3DType[] = ['chair', 'sofa', 'laptop', 'smartphone', 'headphones']
const categories = ['electronics', 'home-kitchen', 'groceries', 'fashion', 'beauty', 'sports-fitness', 'travel', 'furniture-decor', 'gaming', 'books-stationery', 'automotive', 'pet-supplies']
type GraphResult = { mode: string; trace: string[]; products: { id: string; slug: string; name: string; price: number; stock: number; rating: number; brand: string }[]; summary?: { returned: number; ranking: string; keywords: string; lowestPrice: number | null; budgetRemainingOnLowest: number | null } }
const skills = [
  ['Core Java', 'Java 21 domain models, collections, validation and service code'],
  ['Spring Boot', 'REST controllers, security, dependency injection and JPA'],
  ['REST APIs', 'Products, authentication, orders and the graph gateway'],
  ['SQL / PostgreSQL', 'Relational catalog, indexes, orders and transactional access'],
  ['JavaScript', 'Async requests, events, WebSocket and WebRTC browser APIs'],
  ['React.js', 'Reusable storefront, details, checkout and engineering components'],
  ['TypeScript', 'Typed catalog, commerce and graph API contracts'],
  ['Three.js', 'Interactive procedural product-type previews'],
  ['WebGL / WebXR', 'GPU-rendered 3D and immersive AR placement demo'],
  ['LLMs', 'Gemini integration; API key required for live generation'],
  ['Agentic AI', 'Existing shopping assistant and screened action execution'],
  ['Tool / Function Calling', 'Agent tools plus LangChain catalog-search tool'],
  ['LangChain / LangGraph', 'Validated Gemini function plan, catalog tool, budget/rating ranking and comparison'],
  ['WebSockets / WebRTC', 'Post-checkout stock notification, diagnostics and two-browser product sharing'],
  ['Docker / Kubernetes', 'Compose stack and Kubernetes deployment manifest'],
  ['AWS / CI/CD', 'Existing GitHub Actions CI and documented AWS deployment path'],
  ['System Design + Performance', 'Bounded queries, one-query type previews, lazy 3D, bounded browser samples, and repeatable API benchmark'],
]

function waitForIce(peer: RTCPeerConnection) {
  return new Promise<void>((resolve, reject) => {
    if (peer.iceGatheringState === 'complete') { resolve(); return }
    const cleanup = () => { clearTimeout(timeout); peer.removeEventListener('icegatheringstatechange', stateChanged) }
    const stateChanged = () => { if (peer.iceGatheringState === 'complete') { cleanup(); resolve() } }
    const timeout = window.setTimeout(() => { cleanup(); reject(new Error('ICE gathering timed out')) }, 8000)
    peer.addEventListener('icegatheringstatechange', stateChanged)
  })
}

export function EngineeringPage() {
  const [params] = useSearchParams()
  const requestedType = params.get('preview') as Product3DType | null
  const [spatialType, setSpatialType] = useState<Product3DType>(requestedType && spatialTypes.includes(requestedType) ? requestedType : 'chair')
  const [category, setCategory] = useState('electronics')
  const [budget, setBudget] = useState('10000')
  const [preference, setPreference] = useState('')
  const [graph, setGraph] = useState<GraphResult | null>(null)
  const [graphStatus, setGraphStatus] = useState('')
  const [busy, setBusy] = useState(false)
  const [socketStatus, setSocketStatus] = useState('Not connected')
  const [rtcStatus, setRtcStatus] = useState('Not started')
  const [performanceStatus, setPerformanceStatus] = useState('Not measured')
  const [measuring, setMeasuring] = useState(false)
  const [show3D, setShow3D] = useState(false)
  const [showAR, setShowAR] = useState(false)
  const [showPeerShare, setShowPeerShare] = useState(false)
  const socket = useRef<WebSocket | null>(null)
  const peers = useRef<RTCPeerConnection[]>([])
  const rtcTimer = useRef<number | undefined>(undefined)

  useEffect(() => () => {
    socket.current?.close()
    peers.current.forEach(peer => peer.close())
    window.clearTimeout(rtcTimer.current)
  }, [])

  async function runGraph() {
    setBusy(true); setGraph(null); setGraphStatus('Running catalog workflow…')
    try {
      const params = new URLSearchParams({ category, budget, preference })
      const response = await fetch(apiUrl('/api/ai/engineering/shortlist?' + params), { signal: AbortSignal.timeout(30000) })
      if (!response.ok) throw new Error('Graph service unavailable. Check the agent service and LANGGRAPH_URL.')
      setGraph(await response.json() as GraphResult)
      setGraphStatus('Workflow completed')
    } catch (error) {
      setGraphStatus(error instanceof Error ? error.message : 'Workflow failed')
    } finally { setBusy(false) }
  }

  function runSocket() {
    socket.current?.close()
    const url = new URL(apiUrl('/ws/technology'), window.location.href)
    url.protocol = url.protocol === 'https:' ? 'wss:' : 'ws:'
    setSocketStatus('Connecting…')
    const connection = new WebSocket(url)
    socket.current = connection
    const start = window.performance.now()
    const timeout = window.setTimeout(() => {
      if (socket.current === connection) { setSocketStatus('Connection timed out'); connection.close() }
    }, 8000)
    connection.onmessage = event => {
      if (socket.current !== connection) return
      if (event.data === 'ready') connection.send('ping')
      else if (typeof event.data === 'string' && event.data.startsWith('pong ')) {
        setSocketStatus('Server replied in ' + Math.round(window.performance.now() - start) + ' ms · ' + event.data.slice(5))
        window.clearTimeout(timeout); connection.close()
      }
    }
    connection.onerror = () => { if (socket.current === connection) setSocketStatus('WebSocket unavailable'); window.clearTimeout(timeout) }
    connection.onclose = () => window.clearTimeout(timeout)
  }

  async function runRtc() {
    peers.current.forEach(peer => peer.close())
    window.clearTimeout(rtcTimer.current)
    setRtcStatus('Negotiating two local peers…')
    if (typeof RTCPeerConnection === 'undefined') { setRtcStatus('WebRTC is unsupported'); return }
    const a = new RTCPeerConnection({ iceServers: [] })
    const b = new RTCPeerConnection({ iceServers: [] })
    peers.current = [a, b]
    const close = () => { a.close(); b.close(); window.clearTimeout(rtcTimer.current) }
    try {
      rtcTimer.current = window.setTimeout(() => { if (peers.current[0] === a) setRtcStatus('Peer connection timed out'); close() }, 20000)
      b.ondatachannel = event => {
        event.channel.onmessage = message => {
          if (peers.current[0] !== a) return
          setRtcStatus('Peer B received: ' + String(message.data) + ' · real RTCDataChannel (local demo)')
          close()
        }
      }
      const channel = a.createDataChannel('catalog-share')
      channel.onopen = () => channel.send('ShopSense catalog shared')
      await a.setLocalDescription(await a.createOffer())
      await waitForIce(a)
      await b.setRemoteDescription(a.localDescription!)
      await b.setLocalDescription(await b.createAnswer())
      await waitForIce(b)
      await a.setRemoteDescription(b.localDescription!)
    } catch { if (peers.current[0] === a) setRtcStatus('Peer negotiation failed'); close() }
  }

  async function measureCatalog() {
    setMeasuring(true)
    const start = window.performance.now()
    try {
      const durations: number[] = []
      let total = 0
      for (let sample = 0; sample < 5; sample++) {
        const requestStart = window.performance.now()
        const result = await getProducts({ size: 12, category }, AbortSignal.timeout(10000))
        durations.push(Math.round(window.performance.now() - requestStart))
        total = result.totalElements
      }
      durations.sort((a, b) => a - b)
      setPerformanceStatus('5 sequential requests · median ' + durations[2] + ' ms · slowest ' + durations[4] + ' ms · ' + total + ' matched · total ' + Math.round(window.performance.now() - start) + ' ms')
    } catch { setPerformanceStatus('Catalog request failed') }
    finally { setMeasuring(false) }
  }

  return <main className="route-page engineering-page">
    <Link className="brand route-brand" to="/"><span className="brand-mark">S</span><span>ShopSense <i>AI</i></span></Link>
    <Link to="/" className="text-link">← Storefront</Link>
    <h1>Engineering lab</h1>
    <p className="route-description">Explore the actual ShopSense stack, inspect service responses and try the spatial and real-time demos.</p>
    <div className="engineering-grid">
      <section className="engineering-panel">
        <h2>Catalog agent workflow</h2>
        <p>Spring calls LangGraph. Gemini can choose search terms and ranking; the catalog tool and verification nodes enforce your category, stock and budget.</p>
        <form onSubmit={event => { event.preventDefault(); void runGraph() }}>
          <label>Category<select value={category} onChange={event => setCategory(event.target.value)}>{categories.map(value => <option key={value}>{value}</option>)}</select></label>
          <label>Budget (₹)<input type="number" min="1" max="1000000" required value={budget} onChange={event => setBudget(event.target.value)} /></label>
          <label>Shopping preference (optional)<input maxLength={240} value={preference} onChange={event => setPreference(event.target.value)} placeholder="e.g. highest-rated laptop" /></label><button className="dark-button" disabled={busy} type="submit">{busy ? 'Running…' : 'Run workflow'}</button>
        </form>
        <p role="status">{graphStatus}</p>
        {graph && <><p>{graph.mode}</p><ol>{graph.trace.map(step => <li key={step}>{step}</li>)}</ol>{graph.summary && <p>Ranked by {graph.summary.ranking} · {graph.summary.returned} verified products{graph.summary.budgetRemainingOnLowest !== null && ` · ₹${graph.summary.budgetRemainingOnLowest.toLocaleString('en-IN')} left after lowest-priced result`}</p>}{graph.products.length === 0 ? <p>No in-stock products matched.</p> : <ul>{graph.products.map(product => <li key={product.id}><Link to={productHref(product)}>{product.name}</Link> · ₹{product.price.toLocaleString('en-IN')} · {product.stock} in stock · ★ {product.rating}</li>)}</ul>}</>}
        <Link to="/assistant">Open the Gemini shopping assistant →</Link>
      </section>
      <section className="engineering-panel">
        <h2>Real-time communication</h2>
        <p>Connect to the Spring WebSocket endpoint or negotiate a real WebRTC data channel between two peers on this browser. No remote calling infrastructure is configured.</p>
        <button className="dark-button" onClick={runSocket}>Test WebSocket</button><p role="status">{socketStatus}</p>
        <button className="dark-button" onClick={() => void runRtc()}>Test WebRTC</button><p role="status">{rtcStatus}</p>
        <button className="secondary-button" type="button" onClick={() => setShowPeerShare(value => !value)}>{showPeerShare ? "Close peer sharing" : "Share with another browser"}</button>{showPeerShare && <Suspense fallback={<p>Loading peer sharing…</p>}><PeerCatalogShare /></Suspense>}<h3>Catalog response time</h3><button className="dark-button" disabled={measuring} onClick={() => void measureCatalog()}>Measure 5 REST requests</button><p role="status">{performanceStatus}</p>
      </section>
      <section className="engineering-panel">
        <h2>Spatial commerce</h2>
        <p>Generic product-type geometry, not a precise manufacturer model. Immersive AR needs a compatible device and HTTPS or localhost.</p>
        <label>Product type<select value={spatialType} onChange={event => setSpatialType(event.target.value as Product3DType)}>{spatialTypes.map(type => <option key={type} value={type}>{type}</option>)}</select></label><div className="engineering-actions"><button className="dark-button" onClick={() => setShow3D(value => !value)}>{show3D ? 'Hide 3D' : 'Try 3D'}</button><button className="dark-button" onClick={() => setShowAR(value => !value)}>{showAR ? 'Close AR' : 'Try WebXR'}</button></div>
        <Suspense fallback={<p>Loading spatial tools…</p>}>{show3D && <SpatialPreview type={spatialType} fallbackImage="/product-image-fallback.svg" />}{showAR && <ARPreview key={spatialType} type={spatialType} />}</Suspense>
      </section>
      <section className="engineering-panel" id="catalog">
        <h2>Catalog integrity</h2>
        <p>Seed listings are demo data. Prices, inventory and specifications are illustrative, not live retailer information. Unverified images are omitted rather than showing another product. Existing administrator photos are retained.</p>
        <p>Model and model-family photo sources (variants may differ; unmodified except preview sizing):</p>
        <ul>
          <li><a href="https://commons.wikimedia.org/wiki/File:AirPods_Pro_2.jpg">AirPods Pro</a> · Aconcagua · <a href="https://creativecommons.org/licenses/by-sa/4.0/">CC BY-SA 4.0</a></li>
          <li><a href="https://commons.wikimedia.org/wiki/File:G502_Hero.jpg">Logitech G502 Hero</a> · Spiileer · <a href="https://creativecommons.org/publicdomain/zero/1.0/">CC0</a></li>
          <li><a href="https://commons.wikimedia.org/wiki/File:Logitech_MX_Master_3S_HS03.jpg">Logitech MX Master 3S</a> · Hayden Schiff · <a href="https://creativecommons.org/licenses/by/4.0/">CC BY 4.0</a></li>
          <li><a href="https://commons.wikimedia.org/wiki/File:Canon_EOS_R50_Black.jpg">Canon EOS R50 (black)</a> · CNEcija12345 · <a href="https://creativecommons.org/licenses/by-sa/4.0/">CC BY-SA 4.0</a></li>
        <li><a href="https://commons.wikimedia.org/wiki/File:Logitech_MX_Keys_YR0073_Wireless_Keyboard.jpg">Logitech MX Keys</a> · TaurusEmerald · <a href="https://creativecommons.org/licenses/by-sa/4.0/">CC BY-SA 4.0</a></li>
          <li><a href="https://commons.wikimedia.org/wiki/File:AirPods_3.jpg">Apple AirPods 3rd Gen</a> · Yovt · <a href="https://creativecommons.org/publicdomain/zero/1.0/">CC0</a></li>
          <li><a href="https://commons.wikimedia.org/wiki/File:MacBook_Air_.jpg">Apple MacBook Air (M1 2020 pictured)</a> · 令和しゃちょー · <a href="https://creativecommons.org/licenses/by-sa/4.0/">CC BY-SA 4.0</a></li>
          <li><a href="https://commons.wikimedia.org/wiki/File:Ikea_Bekant_Sit_Stand_Desk_(19548014198).jpg">IKEA BEKANT (sit/stand variant pictured)</a> · Mack Male · <a href="https://creativecommons.org/licenses/by-sa/2.0/">CC BY-SA 2.0</a></li>
          <li><a href="https://commons.wikimedia.org/wiki/File:Nike_Running_Shoes.jpg">Nike Pegasus (37 pictured)</a> · GautamSudhanshu · <a href="https://creativecommons.org/licenses/by-sa/4.0/">CC BY-SA 4.0</a></li>
          <li><a href="https://commons.wikimedia.org/wiki/File:Levi%27s_501.jpg">Levi’s 501</a> · Köttbulleledaren · <a href="https://creativecommons.org/licenses/by-sa/4.0/">CC BY-SA 4.0</a></li><li><a href="https://commons.wikimedia.org/wiki/File:DeLonghi_Kaffeevollautomat.jpg">De’Longhi automatic coffee maker</a> · De’Longhi Deutschland GmbH · <a href="https://creativecommons.org/licenses/by-sa/2.5/">CC BY-SA 2.5</a></li>
          <li><a href="https://commons.wikimedia.org/wiki/File:Bose_QuietComfort_35_II_Wireless_Headphones.jpg">Bose QuietComfort 35 II (family example)</a> · Carsonjp21 · <a href="https://creativecommons.org/licenses/by-sa/4.0/">CC BY-SA 4.0</a></li>
          <li><a href="https://commons.wikimedia.org/wiki/File:GooglePixel3aAndroid12.jpg">Google Pixel 3a (family example)</a> · ShadowRobotnikULF · <a href="https://creativecommons.org/licenses/by/4.0/">CC BY 4.0</a></li>
          <li><a href="https://commons.wikimedia.org/wiki/File:Samsung_Galaxy_Buds.jpg">Samsung Galaxy Buds 2019</a> · Kskhh · <a href="https://creativecommons.org/licenses/by-sa/4.0/">CC BY-SA 4.0</a></li>
          <li><a href="https://commons.wikimedia.org/wiki/File:Apple_Watch_Series_7_Black_45mm.jpg">Apple Watch Series 7 (family example)</a> · Luther King School Photos · <a href="https://creativecommons.org/licenses/by-sa/4.0/">CC BY-SA 4.0</a></li>
          <li><a href="https://commons.wikimedia.org/wiki/File:Adidas_Ultra_Boost_2015_model_.jpg">Adidas Ultraboost 2015 (family example)</a> · Wet Af · <a href="https://creativecommons.org/licenses/by-sa/4.0/">CC BY-SA 4.0</a></li>
          <li><a href="https://commons.wikimedia.org/wiki/File:Aeron_Chair_by_Herman_Miller_(9446986497).jpg">Herman Miller Aeron chair (family example)</a> · Cubicle Sherpa · <a href="https://creativecommons.org/licenses/by/2.0/">CC BY 2.0</a></li>
          <li><a href="https://commons.wikimedia.org/wiki/File:Asus_vivobook.jpg">ASUS VivoBook (family example)</a> · JIYAJOJU · <a href="https://creativecommons.org/licenses/by-sa/4.0/">CC BY-SA 4.0</a></li></ul>
        <Link to="/shop">Inspect the catalog →</Link>
      </section>
    </div>
    <section className="engineering-panel"><h2>17-skill implementation map</h2><p>Deployment files are provided, not evidence of a live AWS or Kubernetes deployment.</p><dl className="skill-map">{skills.map(([skill, evidence]) => <div key={skill}><dt>{skill}</dt><dd>{evidence}</dd></div>)}</dl></section>
  </main>
}
