# Architecture

A modular monolith keeps authorization, the provider adapter, portfolio projection and risk calculations in one deployable service. Feature packages are `auth`, `snaptrade`, `portfolio`, `risk`, `config`, and `common`. Controllers currently orchestrate session-local reads; before expanding persistence, extract portfolio retrieval and grant lifecycle into separate application services.

React fetches a Zod-validated projection through relative `/api` paths. TanStack Query owns request state. The backend owns credentials and all financial calculations. Synthetic data enters the same portfolio/risk pipeline; it is not a fake provider response.

The production Docker image compiles React into Spring static resources. This makes Render the canonical browser and callback origin. Local Vite proxies API calls to port 8080; localhost cookies are host-scoped across ports. No permissive CORS is needed.

PostgreSQL is configured with Flyway and JPA validation. No tables beyond Flyway metadata are necessary for the session-only implementation. Persistent user accounts, encrypted credentials and snapshots are future migrations, not placeholder entities.

One process holds sessions and coordinates refresh per session. Cache lifetime is 30 seconds for provider read protection; the UI labels retrieval time separately from provider source time. Read requests retry transient 502/503/504 once with jittered backoff under a 20-second overall deadline; 429 is surfaced with Retry-After rather than retried. Server restart clears sessions. Scale-out requires shared sessions, encrypted durable grants and database coordination before adding replicas.

Proposed objectives, not measured results: 99.5% monthly availability excluding provider failures; warm cached dashboard p95 below 1 second; expose source age rather than promise real-time brokerage data. Free-host cold starts can violate latency objectives.
