import { useEffect, useState } from 'react'
import { apiUrl, getProductDetails } from '../services/productService'

export function useLiveStock(productId: string | undefined, onStock: (stock: number) => void) {
  const [status, setStatus] = useState('Connecting live stock…')
  useEffect(() => {
    if (!productId) return
    let stopped = false
    let reconnect: number | undefined
    let connection: WebSocket | undefined
    let attempts = 0
    let revision = 0
    function connect(id: string) {
      const address = new URL(apiUrl('/ws/catalog'), window.location.href)
      address.protocol = address.protocol === 'https:' ? 'wss:' : 'ws:'
      try { connection = new WebSocket(address) } catch { setStatus('Live stock unavailable'); return }
      connection.onopen = () => connection?.send('subscribe ' + id)
      connection.onmessage = event => {
        if (stopped || typeof event.data !== 'string') return
        if (event.data === 'subscribed ' + id) {
          attempts = 0
          setStatus('Live inventory connected')
          // Refresh after subscription so updates missed during reconnect do not remain stale.
          const before = revision
          void getProductDetails({ id }).then(product => { if (!stopped && revision === before) onStock(product.stock ?? 0) }).catch(() => undefined)
        } else {
          const [kind, product, value] = event.data.split(' ')
          const count = Number(value)
          if (kind === 'stock' && product === id && Number.isInteger(count) && count >= 0) { revision++; onStock(count) }
        }
      }
      connection.onerror = () => setStatus('Live inventory reconnecting…')
      connection.onclose = () => {
        if (stopped) return
        setStatus('Live inventory reconnecting…')
        reconnect = window.setTimeout(() => connect(id), Math.min(30000, 2000 * 2 ** attempts++))
      }
    }
    connect(productId)
    return () => { stopped = true; window.clearTimeout(reconnect); connection?.close() }
  }, [productId, onStock])
  return status
}
