# Single-service Render deployment

One repository, one root Dockerfile, one Render Web Service. React assets are packaged inside Spring Boot. APIs, OAuth callback and frontend share one HTTPS origin. Vercel and credentialed CORS are unnecessary. Nothing has been deployed.

## Exact Render settings

| Field | Value |
| --- | --- |
| Name | portfolioguard |
| Branch | main (verified local branch) |
| Runtime | Docker |
| Root directory | blank |
| Dockerfile | ./Dockerfile |
| Docker context | . |
| Instance | Free, 512 MB |
| Health check | /actuator/health |
| Docker command | blank; use image entrypoint |
| Auto deploy | After CI Checks Pass |

Connect the existing GitHub repository without publishing it. Review render.yaml as an alternative Blueprint. Require CI checks in branch protection. Creation/deployment requires approval; no paid upgrades.

## Environment variables

| Variable | Value |
| --- | --- |
| SPRING_PROFILES_ACTIVE | prod |
| PORT | supplied by Render; no SERVER_PORT override needed |
| DATABASE_URL | jdbc:postgresql://ACTUAL-NEON-HOST/DATABASE?sslmode=verify-full |
| DATABASE_USERNAME | dedicated Neon database role |
| DATABASE_PASSWORD | Neon password, entered as a secret |
| SNAPTRADE_OAUTH_CLIENT_ID | existing test OAuth app ID |
| SNAPTRADE_OAUTH_CLIENT_SECRET | existing test OAuth app secret |
| FRONTEND_URL | actual assigned Render HTTPS origin, no trailing slash |
| SNAPTRADE_REDIRECT_URI | actual origin + /api/auth/snaptrade/callback |

Hostname placeholders above are not deployable values. Once Render assigns the URL, configure both URL variables and register the exact callback in the existing SnapTrade test OAuth app. Keep http://localhost:8080/api/auth/snaptrade/callback registered. No production access has been approved. Do not substitute the Commercial consumer key for the OAuth secret.

Neon credentials are runtime-only. Production enforces TLS certificate verification and a three-connection Hikari pool with zero minimum idle. Flyway runs on startup. No database files live in the application container. Current schema only initializes migration history; portfolio and tokens remain volatile session data, not persisted financial records.

## Local development and build

Existing .env remains unchanged. Run bash scripts/api-dev.sh for API port 8080, and npm run dev in portfolioguard-web for Vite port 5173. Local OAuth callback remains on 8080. Do not use prod Secure cookies for plain-HTTP login testing.

Build from repository root with docker build -t portfolioguard:deployment .

Supply database and OAuth settings only when running the container, never as build arguments. Use a separate runtime environment file for smoke tests, an unused loopback host port, and a 512 MB memory limit. Do not commit this file.

## Security and resource limits

Existing CSRF, state, PKCE and session rotation remain enabled. Cookies are HttpOnly/Lax and Secure in production with cookie-only tracking. Requests use relative /api URLs. Tomcat native forwarded-header handling trusts its default private/loopback proxy ranges. Render must sanitize forwarded headers at the edge; verify HTTPS detection on deployment and do not broaden trust to arbitrary clients.

SPA forwarding only applies under /app; invalid /api paths do not receive index.html. Runtime image contains Java and the application jar, runs non-root, and excludes build tools/frontend development dependencies. Docker context excludes .env files, logs and build artifacts.

JVM maximum heap is 45% of container memory, with capped metaspace, direct memory, code cache, two visible CPUs and 512 KB thread stacks. Tomcat uses at most 30 request threads, 200 connections and a 50-request accept queue. Resource caps need actual workload validation; they do not guarantee capacity for unlimited sessions.

## Final release checks

Verify landing, demo, direct /app navigation/reload, API, health, invalid API paths, OAuth start and invalid callback. Test real consent/expiry/revocation after the actual hostname is registered. Check Secure cookies, no-store headers, CSRF and proxy continuity. Inspect image contents/history for secrets and measure docker stats under 512 MB. Free-service cold starts and lost sessions on restart remain limitations.

References: [Blueprint configuration](https://render.com/docs/blueprint-spec), [port binding](https://render.com/docs/web-services), [CI deploy controls](https://render.com/docs/deploys).

## Verification in this workspace

Maven clean verify passed, including PostgreSQL Testcontainers and SPA route isolation. Frontend lint, typecheck, five unit tests and production build passed. Build retains the existing >500 KB chunk warning. Production bundle includes two React Router internal localhost URL fallback literals; application API and OAuth requests are relative and do not target localhost. Do not interpret a raw text match as an application network destination.

The assigned Render hostname is unavailable because deployment was not authorized. Registration of the hosted callback and live HTTPS OAuth verification remain manual steps. Existing local credentials and callback were not changed.

### Container verification — 2026-12-24

Root Docker build succeeded (image portfolioguard:deployment). Ran the final image with 512 MB RAM/swap cap and PORT=10000 mapped to loopback port 18080. Production profile was enabled; ONLY for this isolated local PostgreSQL test, JDBC sslmode was overridden to disable because the disposable database has no TLS certificate. This does not verify Neon TLS; deployed configuration still enforces verify-full.

Measured docker stats: 215 MiB after startup/smoke requests, 217.4 MiB after six desktop/mobile container E2E tests, out of 512 MiB; OOMKilled=false. These are observed samples, not a peak measurement or sustained load guarantee. Runtime UID=100 (app), non-root.

HTTP checks passed: landing, /app, /app/holdings, demo API and health returned 200; unknown API 404 JSON; unauthenticated live API 401; unbound OAuth callback 400; logout without CSRF 403. Dummy OAuth credentials produced a 302 authorization redirect with read scope, state and S256 PKCE. Session cookie was Secure/HttpOnly/Lax. No real token exchange or real brokerage API was invoked.

Six existing demo/live-error browser journeys passed against the packaged container. Jar inspection confirmed static index.html and no .env files. Comparison of packaged application resources and image history against local secret values found no private credentials; the only match was the documented public local-only development database default in application.yml. Production requires explicit DATABASE_PASSWORD. No OAuth secrets are in Docker build arguments or layers copied by this Dockerfile.

An earlier E2E run against the existing Vite proxy failed four demo tests because that proxy returned HTTP 500. The log was retained; it is not represented as a passing run. Actual public HTTPS proxy behavior, real Neon TLS connection, and SnapTrade consent/refresh/revocation remain unverified until approved deployment and callback registration.

Final full Playwright suite: 12/12 passed using a fresh Vite proxy on 5175 connected to the packaged container. Backend: 22/22 tests passed. Build/test logs are in audit-results/deployment/. Temporary test containers were removed after verification. No Render service, Neon project, repository publication, or billable provider call was created.
