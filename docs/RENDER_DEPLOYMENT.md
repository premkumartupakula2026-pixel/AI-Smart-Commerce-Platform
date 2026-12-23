# Deploy and demonstrate ShopSense on Render

Use the existing PostgreSQL database and services (do not recreate the database or reset the catalog).
Back up data before schema changes; never run tests against a live database.

| Service | Dockerfile / context | Health |
|---|---|---|
| Frontend web service | root Dockerfile | / |
| Java backend web service | backend/Dockerfile; backend context | /actuator/health |
| Python agent service | agent-service/Dockerfile; agent-service context | /health for web service |
| PostgreSQL | existing PostgreSQL instance | managed by provider |

1. Connect all services to the same main branch. In each Render service choose **Auto-Deploy: After CI Checks Pass** ([documentation](https://render.com/changelog/skip-auto-deploying-if-ci-checks-fail)). This is Render's native CI-gated CD; it requires setting it in the dashboard.
2. On backend, keep existing DATABASE_URL (JDBC PostgreSQL URL), DATABASE_USERNAME, DATABASE_PASSWORD, secure JWT_SECRET, FRONTEND_URL (exact HTTPS storefront origin), GEMINI_API_KEY and GEMINI_MODEL if using live Gemini. Set LANGGRAPH_URL to the Python service address (private service internal address if available). Keep demo accounts disabled.
3. On the agent, set CATALOG_URL to the Java backend address and optional GEMINI_API_KEY and GEMINI_MODEL. Its Dockerfile listens on port 8000. Prefer a private service in the same region when supported by your plan; optionally use a separate HTTPS web service for demos. A public agent must have appropriate gateway protection/rate limiting; no writes are implemented.
4. On the frontend, set VITE_API_BASE_URL to the deployed backend HTTPS URL **at build time**. Keep VITE_DEMO_MODE=false. Set VITE_WEBRTC_STUN_URL only if you have an approved STUN service; it is public client configuration, not a credential.
5. Deploy the agent, backend and frontend. Open the backend /actuator/health and /api/products?size=1, then the storefront /engineering. Test every diagnostic. A Render cold start or a missing Gemini key may require retry or local routing; do not claim live Gemini was used if the page reports fallback.
6. In two tabs open a demo product; place a test order only in a disposable local/staging catalog. The other tab should receive the committed stock update. Pair two browsers through the product-sharing panel using offer/answer codes; never post connection codes publicly. Different networks need approved STUN/TURN and remote reachability; no video calling or guaranteed remote connection is claimed.
7. Test WebXR on a compatible device with HTTPS. If unsupported show the image or compatibility message.

The project does not provision paid services, configure your Render dashboard, or send live payment requests.
