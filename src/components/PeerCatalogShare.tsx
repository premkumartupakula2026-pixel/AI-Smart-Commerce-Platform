import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'

const uuid = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i

function waitForIce(peer: RTCPeerConnection) {
  return new Promise<void>((resolve, reject) => {
    if (peer.iceGatheringState === 'complete') { resolve(); return }
    const cleanup = () => { clearTimeout(timeout); peer.removeEventListener('icegatheringstatechange', change) }
    const change = () => { if (peer.iceGatheringState === 'complete') { cleanup(); resolve() } }
    const timeout = window.setTimeout(() => { cleanup(); reject(new Error('Network candidate gathering timed out')) }, 12000)
    peer.addEventListener('icegatheringstatechange', change)
  })
}

function parseSignal(text: string, expected: 'offer' | 'answer'): RTCSessionDescriptionInit {
  if (text.length > 100000) throw new Error('Connection code is too large')
  const result = JSON.parse(text) as RTCSessionDescriptionInit
  if (result.type !== expected || typeof result.sdp !== 'string') throw new Error('Paste the correct connection code')
  return result
}

export default function PeerCatalogShare() {
  const peer = useRef<RTCPeerConnection | null>(null)
  const channel = useRef<RTCDataChannel | null>(null)
  const mounted = useRef(true)
  const [outgoing, setOutgoing] = useState('')
  const [incoming, setIncoming] = useState('')
  const [status, setStatus] = useState('Not connected')
  const [connected, setConnected] = useState(false)
  const [busy, setBusy] = useState(false)
  const [productId, setProductId] = useState('')
  const [received, setReceived] = useState('')

  useEffect(() => {
    mounted.current = true
    return () => { mounted.current = false; peer.current?.close(); channel.current = null }
  }, [])

  function bindConnection(data: RTCDataChannel, connection: RTCPeerConnection) {
    channel.current = data
    data.onopen = () => { if (peer.current === connection) { setConnected(true); setStatus('Peer connected securely over WebRTC') } }
    data.onclose = () => { if (peer.current === connection) { setConnected(false); setStatus('Peer disconnected') } }
    data.onmessage = event => {
      if (peer.current === connection && typeof event.data === 'string' && uuid.test(event.data)) {
        setReceived(event.data)
        setStatus('Product link received directly from peer')
      }
    }
  }

  function newPeer() {
    const old = peer.current
    peer.current = null
    old?.close()
    setConnected(false)
    setReceived('')
    setOutgoing('')
    if (typeof RTCPeerConnection === 'undefined') throw new Error('WebRTC is unavailable in this browser')
    const stunUrl = import.meta.env.VITE_WEBRTC_STUN_URL?.trim()
    const next = new RTCPeerConnection({ iceServers: stunUrl ? [{ urls: stunUrl }] : [] })
    peer.current = next
    next.onconnectionstatechange = () => {
      if (peer.current !== next) return
      if (next.connectionState === 'failed' || next.connectionState === 'disconnected') {
        setConnected(false)
        setStatus('Peer network unavailable. Retry on the same network or configure approved STUN/TURN infrastructure.')
      }
    }
    next.ondatachannel = event => bindConnection(event.channel, next)
    return next
  }

  async function negotiate(action: 'offer' | 'answer' | 'apply') {
    setBusy(true)
    try {
      if (action === 'apply') {
        if (!peer.current || peer.current.signalingState !== 'have-local-offer') throw new Error('Create an offer first')
        await peer.current.setRemoteDescription(parseSignal(incoming, 'answer'))
        setStatus('Waiting for peer connection…')
        return
      }
      const offer = action === 'answer' ? parseSignal(incoming, 'offer') : null
      const connection = newPeer()
      if (offer) {
        await connection.setRemoteDescription(offer)
        await connection.setLocalDescription(await connection.createAnswer())
      } else {
        bindConnection(connection.createDataChannel('shopsense-products', { ordered: true }), connection)
        await connection.setLocalDescription(await connection.createOffer())
      }
      await waitForIce(connection)
      if (!mounted.current || peer.current !== connection) return
      setOutgoing(JSON.stringify(connection.localDescription))
      setStatus(offer ? 'Share this answer back to your peer' : 'Share this offer with your peer')
    } catch (error) {
      if (mounted.current) setStatus(error instanceof Error ? error.message : 'Peer connection failed')
    } finally { if (mounted.current) setBusy(false) }
  }

  function disconnect() {
    const current = peer.current
    peer.current = null
    current?.close()
    channel.current = null
    setConnected(false)
    setOutgoing('')
    setIncoming('')
    setReceived('')
    setStatus('Disconnected')
  }

  return <div>
    <h3>Share a product with another browser</h3>
    <p>Open this panel on two devices. Create an offer, share it privately, create an answer on the second browser, then apply it on the first. Local network connections work without a server; other networks may require STUN/TURN.</p>
    <label>Received connection code<textarea rows={3} maxLength={100000} value={incoming} onChange={event => setIncoming(event.target.value)} /></label>
    <div className="engineering-actions">
      <button type="button" className="secondary-button" disabled={busy || connected} onClick={() => void negotiate('offer')}>Create offer</button>
      <button type="button" className="secondary-button" disabled={busy || connected || !incoming} onClick={() => void negotiate('answer')}>Create answer</button>
      <button type="button" className="secondary-button" disabled={busy || connected || !incoming} onClick={() => void negotiate('apply')}>Apply answer</button>
      <button type="button" className="secondary-button" disabled={busy} onClick={disconnect}>Disconnect</button>
    </div>
    {outgoing && <label>Connection code to share privately<textarea rows={3} readOnly value={outgoing} onFocus={event => event.target.select()} /></label>}
    <p role="status">{status}</p>
    <label>Product UUID (from /products/id/...)<input value={productId} maxLength={36} placeholder="Product ID" onChange={event => setProductId(event.target.value)} /></label>
    <button className="dark-button" type="button" disabled={!connected || !uuid.test(productId)} onClick={() => {
      try {
        if (channel.current?.readyState !== 'open') throw new Error('Data channel is closed')
        channel.current.send(productId)
        setStatus('Product ID sent directly to peer')
      } catch { setStatus('Product could not be sent') }
    }}>Send product</button>
    {received && <p><Link to={'/products/id/' + received}>Open received product</Link></p>}
  </div>
}
