# Engineering lab — run and validate

Open http://localhost:5173/engineering after running `docker compose up --build`.
For manual development, start the Java backend on 8080, Python service on 8000 with CATALOG_URL=http://localhost:8080, and set LANGGRAPH_URL=http://localhost:8000 for Java.

The lab shows evidence for the 17 Novac interview skills:

| Skill | Implementation |
|---|---|
| Java / Spring Boot | Domain entities, service classes, dependency injection, security, validation |
| REST APIs | Swagger/OpenAPI, catalog/commerce REST endpoints and graph gateway |
| SQL/PostgreSQL | JPA + PostgreSQL, indexed catalog, transactions and relationships |
| JavaScript / React / TypeScript | Storefront components, request state, typed contracts, native browser APIs |
| Three.js / WebGL | React Three Fiber viewer, explicit zoom, WebGL 2 preflight, context-loss handling and image/error boundary fallback |
| WebXR | Real immersive-ar session and floor hit-test marker; tap/select to place five generic product types with approximate dimensions |
| LLM | Gemini integration, optional API key and model configuration |
| Agentic AI / tool calling | Existing assistant executes validated shopping tools; separate read-only graph |
| LangChain / LangGraph | Python graph: validate → optional Gemini native function choice → LangChain catalog_search → verify/rank → compare; deterministic fallback |
| WebSocket | Read-only ping/pong plus committed stock notifications subscribed by product ID; configured origins only |
| WebRTC | Local peer test and manual two-browser offer/answer pairing for product UUID sharing; optional STUN, no guaranteed cross-network connectivity or camera |
| Docker / Kubernetes | Four-service local Compose; Kubernetes workload, disposable kind cluster smoke test script and manual workflow |
| AWS / CI/CD | GitHub Actions frontend/browser/Java/PostgreSQL/graph checks; manual AWS ECR OIDC publishing workflow, S3 asset script, and deployment procedure below |
| System design / performance | Pagination limits, single projection query for type previews, lazy spatial modules; five browser request timings and bounded Python API benchmark; row locks for checkout inventory |

## AWS deployment example (not provisioned or tested)

AWS resources can incur charges. This is a deployment recipe, not an existing live environment.

1. Provision a private RDS PostgreSQL instance, EKS cluster, ingress controller with TLS, and three private ECR repositories. Configure security groups to allow database traffic from the workload only.
2. Authenticate Docker to the ECR registry using IAM credentials or GitHub Actions OIDC. Avoid committing keys. Build the three images:
   - `docker build -t shopsense-backend:local backend`
   - `docker build -t shopsense-agent:local agent-service`
   - `docker build --build-arg VITE_API_BASE_URL= -t shopsense-frontend:local .` (same-origin API via ingress).
3. Tag/push the images by immutable commit SHA. Replace the three example image names in `deploy/kubernetes/shopsense.yaml` with ECR image URIs. Replace both hostname values with your real TLS hostname; configure the ingress class for the chosen controller.
4. Create the namespace's Kubernetes Secret `shopsense-secrets` securely with DATABASE_URL, DATABASE_USERNAME, DATABASE_PASSWORD, JWT_SECRET and optionally GEMINI_API_KEY/GEMINI_MODEL. Set RDS SSL in the JDBC URL. Create TLS secret `shopsense-tls` using the chosen certificate management system. Keep demo accounts disabled. Rotate any existing demo credentials and default JWT secrets before public exposure.
5. Inspect and apply the manifests; check rollout and application health. Run the engineering lab and demo on the TLS hostname. CI verifies source; continuous production deployment must be deliberately configured using OIDC, scoped IAM, approvals and rollback.

**Before scaling:** replace automatic schema updates/seed execution with versioned migrations; use a managed external broker for cross-instance notifications and implement authenticated automated WebRTC signaling/TURN for remote support. One backend replica in the example avoids concurrent seeding. Add rate limiting, secret rotation, load tests, backups, observability, and catalog supplier data before production.

## Verification
- Java: `mvn -f backend/pom.xml test`
- React: `npm ci && npm run lint && npm run build`
- Graph: `cd agent-service && python -m pip install -r requirements.txt && python -m unittest -v`
- Compose: `docker compose up --build`; test buttons in the lab on a running stack.
- Verify AR on an AR-compatible HTTPS device; desktop fallback is expected.
- See [catalog data and photo sources](catalog-images.md).

## Practical verification additions

- Run frontend browser tests with npm ci, npm run build, npm install --no-save --package-lock=false @playwright/test@1.56.1, npx playwright install chromium, and npx playwright test --config=playwright.config.mjs. Tests exercise on-demand rendering bundle, forced WebGL fallback and two-tab WebRTC transfer. Actual GPU and compatible AR device testing are still required.
- CI runs purchase and concurrent last-unit checkout regressions against its isolated PostgreSQL service. The test defaults to a disposable H2 database locally. Never set SHOPSENSE_TEST_DB_* to an existing/live database: the test schema is create/drop.
- Inventory is locked in checkout transactions; stock notifications only emit public product IDs and stock after commit. Notifications are in-process; use a broker for multiple replicas. Admin edits do not yet broadcast.
- Use `python scripts/catalog-performance.py --requests 20` against a local Compose stack for a bounded read-only benchmark (up to four concurrent requests). Record actual median/p95/error count; no made-up benchmark results.
- Run `bash scripts/kind-smoke.sh` on a machine with Docker, kind, kubectl and curl. It builds local images, starts a fresh disposable cluster and PostgreSQL, verifies HTTP and LangGraph; cleans up its own cluster. Or run the manual GitHub workflow. No existing Kubernetes cluster is required.
- AWS: to publish images, create scoped ECR repositories and configure a GitHub environment `aws-publish` with AWS_REGION variable and AWS_ROLE_ARN secret for OIDC. Limit the role to the protected main branch/environment with ECR permissions only. Manually run AWS ECR image publishing and type PUBLISH. This uploads to existing repositories; it does not provision AWS or deploy EKS. Review costs.
- For actual product photography you have permission to use: configure a private S3 bucket, CloudFront with origin access control, and a least-privilege AWS CLI principal. Set AWS_S3_BUCKET and ASSET_BASE_URL and run `bash scripts/publish-product-image.sh path/to/photo SKU`. Paste the returned HTTPS URL into the corresponding admin product. The content-hashed object key makes images cacheable; preserve licensing and match actual SKU/variant. No AWS keys in source.
- [Render deployment and CI-gated CD instructions](RENDER_DEPLOYMENT.md).

## Product photo and 3D identity

The customer product page must never substitute a generic model for the selected SKU. When an exact licensed mesh is unavailable, the interactive preview shows the very same catalog photo in a Three.js CSS3D perspective scene. It works without WebGL texture CORS, can tilt and zoom, and intentionally does not invent unseen product surfaces. The Engineering Lab remains the place to demonstrate the generic WebGL procedural models and AR.

To register an actual product model: obtain a licensed GLB of the exact SKU and variant, store it in `public/models/<sku>.glb` using letters/numbers/underscores/hyphens, and add a record to `src/components/productModels.ts` keyed by the database SKU. Include the exact listing name, exact catalog image URL, same-origin GLB path, and source/license attribution. A match requires all those fields. Do not register a generic model as a brand-specific one. Missing and failed assets never fall back to an unrelated generic object.
