# PortfolioGuard status

Updated 2026-12-24. This is an implemented and locally tested initial application, **not a completed production submission**. The user completed local OAuth and supplied a screenshot of the populated live workspace; provider-backed initial account/holdings retrieval is user-observed. Refresh, revocation and public deployment remain unverified live.

## Completed

- Inspected starter and migrated to Java 21 / Spring Boot 3.5.16 monorepo with Maven Wrapper.
- Reviewed official OAuth guide, discovery JSON, full OpenAPI schema, dashboard public page and careers requirements.
- Backend authorization-code flow: read-only scope, random expiring single-use state, S256 PKCE, Basic client authentication, session rotation, expiry handling, serialized rotating refresh, single 401 refresh/replay, logout, revocation.
- Account, balances, positions and connection-health adapters using documented endpoints. Session-bound account discovery; no user-supplied account IDs accepted.
- Dashboard, holdings search/sort/account/currency filters, risk analysis, connections and settings.
- Shared demo/live BigDecimal risk engine: per-currency asset/top-five/account concentration, duplicate holdings, currency exposure, cash allocation and stale data observations.
- Synthetic demo, light/dark themes, responsive UI, loading/error/empty states; actual desktop/mobile screenshots in docs/screenshots.
- CSRF, HttpOnly/Lax cookies, production Secure flag, CSP, no-store, sanitized errors, correlation IDs, bounded in-process rate limiter.
- Explicit connect/read/overall HTTP timeouts, one jittered retry for transient read 502/503/504, 429 Retry-After propagation without blind retry, 30-second session cache and partial account failures.
- PostgreSQL/Flyway setup and Docker-backed migration test. No unnecessary placeholder entity tables.
- Multi-stage non-root Dockerfiles, Compose config, Render blueprint, Vercel static config, CI workflows and setup/deployment/security/interview documentation.

## Actual verification

- Backend `mvn -o verify`: 18 tests passed, zero failures/errors/skips. Includes JUnit/Mockito OAuth lifecycle, CSRF with MockMvc, WireMock Bearer/429/timeout behavior and Testcontainers PostgreSQL migration repeatability.
- Frontend formatting check, strict TypeScript check, production build and 3 Vitest tests passed. Build warns about a 783 kB JS bundle; code splitting remains an optimization.
- Playwright: 4 journeys passed (desktop/mobile), covering demo, filtering, currency switch, risk navigation, chart rendering and live-mode isolation. Screenshots visually inspected.
- npm audit after upgrading Vitest: zero reported vulnerabilities. This is a point-in-time frontend dependency report, not proof of complete security.
- Local PostgreSQL container and API started successfully; Vite development server available at http://localhost:5173.
- Provider simulations are mocked; Testcontainers uses actual PostgreSQL. Neither is live OAuth verification.

## Remaining / production gates

- Local initial OAuth/account retrieval is user-observed; still validate live expiry, refresh-token rotation, revocation, and whether connected accounts are sandbox or real brokerage accounts.
- Public hosting and real production callback registration. No deployment URL exists yet.
- Durable encrypted credentials, stable user identity and shared sessions if persistence/scale-out is required. Current tokens and portfolios exist only in one process's session memory and disappear on restart/inactivity/logout.
- More complete API response fixtures, unusual instrument coverage, retry-success tests, synchronization ownership/idempotency tests, accessibility audit and production proxy acceptance.
- OpenAPI/Swagger, OpenTelemetry export, structured audit events, complete backend vulnerability scanning and durable stale-data fallback.
- Broader rule configuration (currently single-asset UI setting; top-five/account query parameters), currency-specific coverage indicators and separate positions freshness metadata.
- Tailwind/shadcn not integrated; frontend currently uses custom CSS. JPA is configured but has no persistent domain entities yet. Financial domain services should be extracted further from orchestration controllers as persistence is added.
- P1 transactions, alert history/acknowledgment/deduplication and snapshots not implemented. Optional AI deferred; deterministic explanations work without AI.
- CI configuration prepared but not executed by GitHub. Full Docker image build/deployment not verified. Image packaging relies on CI tests; tests needing Docker are run outside image build.
- Vercel config alone serves static UI; an actual-origin proxy/callback configuration is still required for a standalone Vercel live app. Recommended submission serves web/API together on Render.

## Decisions / limitations

- One modular monolith and one database; no microservices, Redis or Kafka.
- Read-only and minimally retained data. No trade, transfer or order placement code.
- Missing/unsupported values remain unavailable. No FX mixing or fabricated history. Concentration denominator is known positive long holdings per currency, excluding cash equivalents; this is not portfolio-wide economic risk or ETF look-through.
- Manual refresh fetches provider-cached data, does not force or purchase a brokerage refresh.
- Single-instance memory sessions mean reconnect after service restart; Render Free cold starts affect recruiter experience.
- Spring states 3.5.16 is the final OSS 3.5 release; review support/upgrade options before long-lived production use.
- This workspace has no usable Git metadata. No repository was published, no commit was made, and no paid resources were provisioned.

## Manual configuration

Copy `.env.example` to ignored `.env` and set the **OAuth app** ID/secret from Build → OAuth Apps. Do not assume the supplied Commercial ID `KADI-TEST-NNWYZ` is the OAuth ID. Use the exact registered local callback `http://localhost:8080/api/auth/snaptrade/callback`. Start using `bash scripts/api-dev.sh` so variables are explicitly exported. Never paste secrets into chat.

For hosted acceptance, create Neon/Render accounts/resources on approved plans, obtain the real HTTPS origin, register that callback, then test. See docs/deployment.md. Docker is available locally, but this environment lacks the Compose plugin; the development PostgreSQL container was started with `docker run` instead.

## Final verification notes

- Maven Wrapper confirmed: Maven 3.9.11 running Java 21.
- Final backend verify completed successfully: 18 tests, zero failures/errors/skips.
- Final frontend formatting/typecheck/build succeeded; Vitest 3/3 and Playwright 4/4 passed.
- Test runners are explicitly separated: Vitest runs src unit tests; Playwright runs e2e browser tests.
- The initial secret scan flagged an unused Spring-generated test login password in a build report. The unused test login auto-configuration was removed, tests rerun, and the scan repeated.
- Final Gitleaks v8.24.3 scan: no leaks found (redacted, read-only repository directory scan).

## Live OAuth setup check

- Local OAuth ID/secret are configured in ignored `.env`; values were not printed.
- Restarted backend with `scripts/api-dev.sh`, which explicitly loads `.env`.
- Readiness returned UP; auth session reports configured=true, connected=false.
- Authorization initiation returned 302 to SnapTrade's documented authorization endpoint with read scope, S256 PKCE, state, and the correct local callback.
- This verifies local configuration and redirect construction only. SnapTrade has not yet accepted/exchanged a real authorization code.
- Browser automation host was unavailable. User must open the local app, select Connect with SnapTrade and complete sign-in/consent before callback/account retrieval can be validated.

## IntelliJ project import repair — 2026-12-24

- Confirmed installed Java 21 and IntelliJ's registered SDK named `21`.
- Found IntelliJ still importing the old root POM location after the backend moved into its subdirectory.
- Added a root Maven aggregator for the backend, selected the installed SDK in local IntelliJ configuration, and set the backend Spring Boot parent relativePath explicitly to avoid resolving the workspace POM as its parent.
- Verified root Maven compilation succeeds. IDE reload/reopen is needed to refresh IntelliJ's in-memory project model; GUI recognition has not been observed directly.
- README now documents opening the root POM and running the environment-loading development script from IntelliJ's terminal.

## Blank-screen investigation — 2026-12-24

- Vite on port 5173 served the correct application HTML and modules; a fresh Chrome and a fresh Brave instance both rendered the landing page without JavaScript errors. The reported blank screen in the existing Brave profile was not reproduced, so its cause is not confirmed.
- Added static startup content and a dynamic application bootstrap with actionable recovery text on module-download failure. The fallback explains the JavaScript requirement even when scripts are blocked.
- Strict TypeScript, frontend formatting and production build passed during this change. Existing four demo/live-isolation journeys passed. Startup regression tests passed 6/6 in Chrome and 6/6 in Brave, covering desktop/mobile startup, simulated failed module downloads and disabled JavaScript.
- User's existing tab still needs a hard reload; if it remains blank, inspect its first browser-console error before attributing the issue to cache or extensions.

## User-observed OAuth milestone — 2026-12-24

- User reported completing authorization and supplied a screenshot of `/app` showing LIVE WORKSPACE, connected accounts, positions and concentration observations. This provides UI evidence of successful initial authorization and provider-backed data retrieval through the implemented live path.
- No credential values, provider IDs, account amounts or screenshot copies were added to repository documentation. The screenshot does not establish sandbox-vs-real provenance, refresh-token rotation, revoked authorization handling or deployment success.
- The screenshot exposed an internal asset identifier in a concentration explanation. Updated explanations to use symbols/account display names while retaining provider IDs for grouping and weights. The change is pending the next backend restart so the active user's in-memory session is preserved.
- Targeted verification for the explanation change: CoreTests 6/6 passed. Regression verifies that same-symbol/different-ID instruments remain separate in calculations and that asset/account IDs do not appear in explanations. The running backend process was not restarted.
