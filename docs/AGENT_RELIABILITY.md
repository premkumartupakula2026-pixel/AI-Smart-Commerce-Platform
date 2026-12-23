# Agent reliability update

This change addresses false success messages, failed cart/order summaries, unsupported stock checks, ordinal product selection, and deleted conversation access. Tools now commit independently from the conversation log; when a tool fails, its audit record and a truthful error response can be saved without a rollback-only outer transaction. Model-selected mutation tools alone cannot write to a user's cart or wishlist. Only explicit ordinal add commands are accepted, such as "Add the second one to my wishlist". This intentionally does not support arbitrary natural-language mutations yet.

The Gemini client keeps the API key out of the request URL, validates tool names, preserves valid JSON apostrophes, extracts brand/type, and logs sanitized failure classes. Set GEMINI_MODEL to a model available to your project. Without a configured key or successful Gemini response, local catalog routing remains available.

The frontend shared demo session is opt-in (VITE_DEMO_MODE=true); production builds should leave it disabled. Existing server-side demo users and database/JWT secrets need separate hardening before any public production launch. Never use a default admin password or a development JWT secret in a deployed service.

## Regression checks

Run `mvn -f backend/pom.xml test` and `npm ci && npm run lint && npm run build`.

Try these authenticated assistant workflows:
- Search for laptops, then compare the first two.
- Check stock of the first one.
- Add the second one to my wishlist.
- Do not add the first one to my cart.
- Attempt a cart action on an unavailable product.
- Delete a conversation and attempt to resume its ID.

The unit tests exercise failure reporting, explicit mutations, ordinal safety, deleted conversations, and stock checking. Integration tests against PostgreSQL and live Gemini are still needed. This update does not verify product image identity, implement WebXR placement, or prove browser WebSocket delivery.
