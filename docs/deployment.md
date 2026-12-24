# Deployment runbook — not deployed

No public URL is known. No account has been provisioned or charged.

## Recommended: one Render origin

1. Create a Neon Free PostgreSQL project manually. Copy its JDBC-compatible connection URL with `sslmode=require`, user and password into Render secrets. Use a small connection pool. Never commit credentials.
2. Create a Render Free Docker web service from the repository using `render.yaml`. Docker context is repository root. The image serves React and API together as a non-root user.
3. After Render assigns a real HTTPS URL, set FRONTEND_URL to that origin and SNAPTRADE_REDIRECT_URI to that origin plus `/api/auth/snaptrade/callback`. Register this exact URL in SnapTrade OAuth Apps. Use the OAuth app's own client ID/secret.
4. Set SPRING_PROFILES_ACTIVE=prod, DATABASE_URL, DATABASE_USERNAME, DATABASE_PASSWORD. Confirm readiness, then demo and actual OAuth in a fresh browser.
5. Verify cookies are Secure/HttpOnly/Lax, mutating requests require CSRF, callbacks contain no tokens, and API responses are not cached. Do not claim launch before testing denial, expiry and revoke.

Render Free sleeps after 15 idle minutes; cold start is visible to recruiters. Free hours and bandwidth limits apply. Neon Free currently documents 1 GB/project and 5 GB monthly public network transfer. Review dashboard limits before launch; do not enable paid upgrades without approval.

## Vercel option

`portfolioguard-web/vercel.json` configures static build and SPA routing only; it is **not** a complete live API deployment. Prefer the Render same-origin app for the submission. To host the actual app on Vercel, add an external rewrite for `/api/:path*` to the actual Render origin and register the **Vercel-origin** callback, with FRONTEND_URL matching it. OAuth must initiate via that same Vercel proxy. Test cookie forwarding, callback/session continuity and no-store behavior. This differs from a direct backend callback; never combine them. Alternatively publish only a landing page on Vercel with links to the canonical Render app.

## Sources reviewed 2026-12-23

- https://render.com/docs/free
- https://render.com/docs/your-first-deploy
- https://vercel.com/docs/routing/rewrites
- https://neon.com/docs/introduction/plans
- https://spring.io/blog/2026/06/25/spring-boot-3-5-16-available-now/

For rollback deploy the preceding verified image. Sessions are lost on restart. No durable financial data needs migration rollback in this initial release.

## Audit update — 2026-12-24

Same-origin Render hosting remains the simplest option: one TLS endpoint, no credentialed CORS, and no third-party cookies. Vercel plus Render can preserve a single browser origin with a reverse proxy, but introduces cookie forwarding, proxy timeout, cache and rate-limit verification. Direct cross-origin hosting requires a different cookie/CORS/CSRF design and has not been enabled.

For the requested Vercel frontend, configure the project root as `portfolioguard-web`. Before deployment, set `API_ORIGIN` locally to the assigned HTTPS Render origin, then run `node scripts/configure-vercel.mjs`. Deploy using Vercel CLI's `--local-config vercel.generated.json` option. The generated file is ignored and contains no credentials. Register the Vercel origin plus `/api/auth/snaptrade/callback`; set backend FRONTEND_URL to the Vercel origin. Never initiate OAuth on the Render origin in this topology. Static vercel.json alone does not proxy the API. Validate this configuration in a preview before production.

Set Render auto-deploy to **After CI Checks Pass**, require all verification jobs in branch protection, and use manual Vercel promotion after the same checks. No deploy hooks, accounts or paid resources were created. See [Render deployment controls](https://render.com/docs/deploys) and [Vercel rewrites](https://vercel.com/docs/rewrites).

Neon: use TLS with certificate verification (`sslmode=verify-full`) and a least-privilege database role; Flyway runs at startup. The current migration only initializes schema history. There are no stored financial rows to delete. Rotate the database credential previously present in .env.example before proceeding. Review [Neon secure connections](https://neon.com/docs/connect/connect-securely). Verify free-tier eligibility and provider billing in the dashboards; do not enable paid upgrades.
