# ShopSense AI

ShopSense AI is a recruiter-ready AI commerce platform with a 12-category demo catalog, dependent filters, grounded product discovery, cart, wishlist, checkout, orders, reviews, and admin workflows.

## Product direction

- AI-first discovery with natural language prompts
- Curated product browsing and recommendation surfaces
- Responsive, accessible customer experience
- Cascading category, product type, and brand filters sourced from database records
- Grounded AI search, assistant, recommendations, similar products, comparison, and budget bundles
- JWT authentication with customer and admin roles

## Stack

React + TypeScript + Vite, Spring Boot 3, Java 21, Spring Security, JWT, BCrypt, Spring Data JPA, PostgreSQL, Maven, Docker Compose.

## Run locally

1. Copy `.env.example` to `.env` and replace secrets.
2. Start PostgreSQL with `docker compose up postgres -d`, or run the complete stack with `docker compose up --build`.
3. Run the frontend with `npm run dev`.
4. If not using the complete Compose stack, run the backend from `backend/` with `mvn spring-boot:run`.
5. Open `http://localhost:5173` for the storefront, `http://localhost:5173/engineering` for the engineering lab, and `http://localhost:8080/swagger-ui/index.html` (8081 with Compose) for API docs.

## Catalog

The demo seed supplies 24 original ShopSense Studio products, exactly two in each of 12 categories. Each uses a locally hosted GLB and a thumbnail rendered from the same mesh. The startup migration archives displaced products, removes obsolete cart/wishlist entries, and retains existing accounts and historical orders. See [catalog integrity](docs/catalog-images.md).

## AI examples

- `best headphones under 10000`
- `Samsung smartphone under 30000`
- `dog food for puppies`
- `laptop for coding under 70000`

AI responses are grounded in database product records and return the stored product image and link.

## Environment

Use `.env.example` for `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `JWT_SECRET`, `FRONTEND_URL`, `GEMINI_API_KEY`, `GEMINI_MODEL`, and `VITE_DEMO_MODE`. Shared frontend demo login is disabled by default; enable it explicitly with `VITE_DEMO_MODE=true` only for a local demo. Set it to `false` for production deployments. Fresh demo accounts are disabled by default; only for disposable local demo environments, set SHOPSENSE_DEMO_ACCOUNTS_ENABLED=true. Existing shared accounts must be rotated/revoked by the administrator.

## Verification

- Frontend build: `npm run build`
- Frontend lint: `npm run lint`
- Backend tests: `cd backend && mvn clean test`
- Backend package: `cd backend && mvn clean package`
- Docker: `docker compose build && docker compose up`

See [docs/architecture.md](docs/architecture.md) and [docs/api.md](docs/api.md) for current contracts. Gemini keys belong only in backend environment variables and are intentionally not used by browser code.

See [Agent reliability update](docs/AGENT_RELIABILITY.md) for the agent's command format, safeguards, regression tests, and outstanding deployment limitations.

## Engineering lab

See [the 17-skill implementation map, runbook, and AWS/Kubernetes deployment example](docs/ENGINEERING_LAB.md). AWS resources are not provisioned by this repository.

### Demonstrate the full stack

The Engineering Lab includes on-demand 3D, mobile WebXR compatibility, live REST measurements, optional Gemini-directed LangGraph tools, and peer product sharing. Product details subscribe to committed checkout stock notifications. See [Render setup](docs/RENDER_DEPLOYMENT.md), [Kubernetes/AWS verification](docs/ENGINEERING_LAB.md), and the [catalog photo policy](docs/catalog-images.md). Actual cloud, GPU, mobile AR and multi-network WebRTC require configured infrastructure and device testing.


The 24-product interactive studio adds animated exploded/assembled component views, a looping product showcase, finish previews and 560px physically lit images rendered from each original GLB. See [Three.js and WebXR](docs/THREEJS_WEBXR.md).
