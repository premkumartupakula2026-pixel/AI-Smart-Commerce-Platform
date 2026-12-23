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
| Three.js / WebGL | React Three Fiber viewer with controlled camera and browser fallback |
| WebXR | Real immersive-ar session and floor hit-test marker; tap/select to place a generic chair |
| LLM | Gemini integration, optional API key and model configuration |
| Agentic AI / tool calling | Existing assistant executes validated shopping tools; separate read-only graph |
| LangChain / LangGraph | Python graph: validate → LangChain catalog_search → rank; deterministic workflow, not an LLM planner |
| WebSocket | Read-only ping/pong through Spring WebSocket; configured origins only |
| WebRTC | Two local peers negotiate an actual data channel; no camera, TURN, remote signaling, or remote call claim |
| Docker / Kubernetes | Four-service local Compose; application deployments and ingress example |
| AWS / CI/CD | GitHub Actions tests, AWS ECR/EKS/RDS deployment procedure below |
| System design / performance | Pagination limits, single projection query for type previews, lazy spatial modules; request elapsed time measured on demand |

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

**Before scaling:** replace automatic schema updates/seed execution with versioned migrations; use a managed external broker for cross-instance notifications and implement authenticated WebRTC signaling/TURN for remote support. One backend replica in the example avoids concurrent seeding. Add rate limiting, secret rotation, load tests, backups, observability, and catalog supplier data before production.

## Verification
- Java: `mvn -f backend/pom.xml test`
- React: `npm ci && npm run lint && npm run build`
- Graph: `cd agent-service && python -m pip install -r requirements.txt && python -m unittest -v`
- Compose: `docker compose up --build`; test buttons in the lab on a running stack.
- Verify AR on an AR-compatible HTTPS device; desktop fallback is expected.
- See [catalog data and photo sources](catalog-images.md).
