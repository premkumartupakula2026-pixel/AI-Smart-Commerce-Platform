# ShopSense architecture

```mermaid
flowchart TD
  Browser[React + TypeScript storefront] -->|REST| Api[Spring Boot]
  Browser -->|Lazy viewer| Spatial[Three.js / WebGL / WebXR]
  Browser <-->|Product UUID| Peer[WebRTC peer]
  Browser <-->|Public stock update| Socket[Spring WebSocket]
  Api --> Domain[Java service layer]
  Domain --> DB[(PostgreSQL)]
  Domain --> Gemini[Gemini shopping assistant]
  Api --> Graph[FastAPI LangGraph service]
  Graph --> Gemini
  Graph -->|LangChain catalog tool| Api
  Browser --> Asset[Product images / optional S3 CloudFront]
  Domain -->|After commit| Socket
```

Checkout locks product rows in a consistent order, validates inventory, writes the order and updates stock in one transaction. The event listener broadcasts public inventory only after commit. WebSocket connections are bounded per instance; scaling beyond a single instance requires a shared broker. User credentials and AI provider keys stay server-side. The LangGraph workflow is read-only; it cannot place orders or mutate a cart. Model-derived keywords/ranking are constrained by the explicit category and budget. Kubernetes and AWS workflows require explicit execution and provisioning; Render CD is configured in the dashboard.

See [engineering runbook](ENGINEERING_LAB.md) and [Render deployment](RENDER_DEPLOYMENT.md).
