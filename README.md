# PortfolioGuard

Current deployment target: one Docker Render service serving React and Spring Boot, with Neon PostgreSQL. Use [Dockerfile](Dockerfile), [render.yaml](render.yaml), and [DEPLOYMENT.md](DEPLOYMENT.md). Earlier Vercel instructions are historical and unnecessary for this architecture.

A read-only portfolio workspace for understanding holdings and concentration across brokerage accounts. Built for the SnapTrade Product Engineer application.

**Status:** implemented core application; initial local OAuth and provider-backed portfolio loading were observed in the user’s screenshot on 2026-12-24. Live token refresh/revocation and public deployment remain unverified. See [PROJECT_STATUS.md](PROJECT_STATUS.md) for test evidence and remaining scope. Synthetic demo data is never evidence of a live integration.

See [PRODUCTION_READINESS.md](PRODUCTION_READINESS.md) for the 2026-12-24 audit, actual results, fixes and deployment blockers. Rotate the database credential previously present in the environment example before deployment.

## Try locally

Requires Java 21, Maven 3.9+, Node 24, Docker with Compose.

```sh
cp .env.example .env
# Edit .env locally; never commit it.
docker compose up -d db
bash scripts/api-dev.sh
# Separate terminal:
cd portfolioguard-web
npm ci
npm run dev
```

Open http://localhost:5173 and select **Explore Demo**. No provider credentials are needed for demo. The script explicitly exports `.env`; Spring does not load it automatically. Only source a trusted local file.

For the complete same-origin local container: `docker compose up --build`. Open http://localhost:8080. Keep the registered callback `http://localhost:8080/api/auth/snaptrade/callback`.

## IntelliJ IDEA

Open the repository's root `pom.xml` as a project. It imports the backend as a Maven module; the frontend remains in the same workspace. Reload Maven projects if this workspace was already open before the root POM was added.

Use Java 21 as the Project SDK and Maven runner JRE. On this machine the installed JDK is `/usr/lib/jvm/java-21-openjdk-amd64` (registered in IntelliJ as `21`). If Java source folders are not recognized, import/reload the root `pom.xml` instead of marking folders manually.

To run with the ignored root `.env`, use the IntelliJ terminal from the repository root:

```sh
bash scripts/api-dev.sh
```

In a second terminal, run `cd portfolioguard-web && npm run dev`. Opening the Java main class directly does not load `.env`; configure its environment explicitly if you create an IDE application run configuration. Do not copy credentials into a shared run configuration.

## What it does

- Public landing page and interactive synthetic demo.
- Authorization code + S256 PKCE using SnapTrade OAuth app credentials, read scope only.
- Backend-only tokens, session rotation, coordinated token refresh, logout and grant revocation.
- Investment account discovery, balance and position retrieval, partial failure messages.
- Dashboard and searchable, sortable, account-filtered holdings.
- Separate totals for each currency; no invented FX conversions.
- Explainable concentration, overlap and data-age observations using Java BigDecimal.
- Responsive layouts, light/dark themes and accessible native controls.

Transactions, persistent alerts, snapshots and AI are intentionally not presented as implemented features.

## Screenshots

Actual local synthetic demo, captured with Playwright:

![PortfolioGuard desktop dashboard](docs/screenshots/dashboard-desktop.png)

[Mobile screenshot](docs/screenshots/dashboard-mobile.png)

## Architecture

```mermaid
flowchart LR
  Browser[React browser] -->|same-origin session cookie| API[Spring Boot modular monolith]
  API -->|authorization code + PKCE| OAuth[SnapTrade OAuth]
  API -->|Bearer read requests| SnapTrade[SnapTrade account APIs]
  API --> Risk[BigDecimal risk engine]
  Demo[Synthetic fixtures] --> Risk
  API --> DB[(PostgreSQL / Flyway)]
```

Java 21 / Spring Boot 3.5.16, MVC, WebClient, Spring Security, JPA/Flyway/PostgreSQL, Actuator. React/TypeScript, Vite, TanStack Query, React Router, Recharts, Lucide, Zod. This initial release uses custom CSS rather than Tailwind/shadcn. PostgreSQL migration support is exercised; no financial records or tokens are persisted yet.

## OAuth configuration

Create the app under **Build → OAuth Apps**. Use its own `client_id` and `client_secret`. The Commercial Consumer Key is not the OAuth secret. Confirm whether the supplied `KADI-TEST-NNWYZ` is the OAuth ID; it is deliberately not assumed.

Set `SNAPTRADE_OAUTH_CLIENT_ID`, `SNAPTRADE_OAUTH_CLIENT_SECRET`, `SNAPTRADE_REDIRECT_URI`, `FRONTEND_URL` in `.env`. Register the exact callback. The consenting user needs a SnapTrade Personal workspace with a brokerage connection. [Integration details](docs/snaptrade-integration.md).

Other environment variables: `DATABASE_URL` (JDBC PostgreSQL URL), `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `SERVER_PORT`, `SPRING_PROFILES_ACTIVE=prod` on hosting. `APP_ENCRYPTION_KEY` and `AI_API_KEY` are reserved and unused; do not supply them for this release.

## Verification

```sh
cd portfolioguard-api
./mvnw clean verify  # Docker is required for PostgreSQL Testcontainers
cd ../portfolioguard-web
npm run lint
npm run typecheck
npm test
npm run build
npm audit
npx playwright test # API and Vite servers must be running
```

Tests with provider responses are mocked; they do not validate a real grant. See status for actual executed results. CI also includes secret and dependency scanning; a configured workflow is not a completed scan.

## Deployment and privacy

[Deployment instructions](docs/deployment.md) cover Render Docker, Neon PostgreSQL and Vercel routing. Use one canonical application origin to keep cookies and callbacks aligned. No deployment has been created and no hosting charges have been authorized.

Tokens and retrieved financial data are held in server memory for the session. Session timeout is 30 minutes of inactivity. Logout deletes that local session; disconnect also revokes its current refresh token. Other provider grants must be revoked in SnapTrade. No analytics or AI service receives portfolio data.

[Security](docs/security.md) · [Product decisions](docs/product-decisions.md) · [Architecture](docs/architecture.md) · [Interview preparation](docs/interview-preparation.md) · [SnapTrade feedback](docs/snaptrade-feedback.md)

## Limitations

Single-instance, session-only deployment. Restarting loses sessions. This is not yet a hardened production service. No persistent credential encryption or cross-instance refresh coordination is claimed. Financial values are exact on the backend; browser numbers are for display. Long-only concentration excludes missing values, shorts and cash equivalents; unsupported instrument valuation is unavailable. Manual refresh reads provider data and does not purchase/force an upstream brokerage refresh. Sector data and historical performance are not invented.

Audit checks: Maven 21 tests, frontend 5 tests, Playwright 12 tests passed; lint/typecheck/build passed and npm audit found zero vulnerabilities. Backend dependency scanning remains blocked by scanner download failures. Token encryption and public OAuth lifecycle validation remain outstanding. See the readiness report for precise scope.

[Actual mobile dark-mode screenshot](docs/screenshots/dashboard-dark-mobile.png)
# portfolioguard-api
