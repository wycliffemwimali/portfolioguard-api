# PortfolioGuard pre-deployment audit

Audited locally on 2026-12-24. **Not production-ready.** No deployment or paid resource was created. This directory has no Git metadata, so commit/history review and GitHub execution were unavailable.

## Verified implementation and fixes

- Public landing, synthetic demo, five workspace navigation items, holdings search/account/currency filters, settings, refresh, and light/dark desktop/mobile flows exercised by Playwright.
- Preserved stable provider IDs for calculation identity. Risk labels now include symbol and name; chart labels/tooltips no longer expose composite IDs. Chart and legend share one descending weight order.
- Fixed account filtering to use account ID, including consistent demo account relationships. Same-named accounts no longer share a filter accidentally.
- Unknown currencies and nonfinite values render Unavailable rather than invented dollar amounts. Missing currency produces an incomplete coverage observation.
- Removed hardcoded localhost authorization link; all initiation links use the same-origin API. Added cancellation recovery and explicit unverified test/production provenance text.
- Repeated upstream 401 after refresh clears credentials and portfolio cache. Connection-health authorization failures propagate instead of being swallowed.
- Removed database credentials from the shared environment example. Production database and callback configuration now require explicit environment values; production sessions use Secure, HttpOnly, SameSite=Lax cookies and cookie-only tracking.
- Added E2E CI job and configurable local audit ports; added Vercel proxy configuration generator without hardcoded hosting URLs.

## Actual validation

| Check | Result |
| --- | --- |
| Maven clean verify | PASS: 21 tests, 0 failures/errors/skips, including Docker PostgreSQL migration test |
| Frontend lint | PASS; existing lint command is Prettier formatting, not semantic ESLint |
| TypeScript | PASS |
| Frontend unit tests | PASS: 5 |
| Production frontend build | PASS; main chunk exceeds 500 kB warning remains |
| Playwright | PASS: 12 tests, desktop and mobile against isolated updated API on 8081 and Vite on 5174 |
| npm audit | PASS: 0 reported vulnerabilities |
| Gitleaks filesystem scan | Exit 1: credential in ignored local .env; report redacted. Shared example sanitized. No Git history available |
| Backend dependency scan | BLOCKED: Trivy binary download timed out twice; no clean backend dependency result claimed |
| Hosting, HTTPS cookies, public OAuth | NOT EXECUTED |

Logs are in audit-results/. Intermediate edit failures (JSX syntax and a refresh-path regression) were retained and fixed before final successful runs. Screenshots in docs/screenshots are actual synthetic demo captures; desktop light and mobile dark screenshots were visually reviewed. Automated checks do not establish full WCAG compliance.

## Financial review

RiskEngine uses BigDecimal. Denominator for asset, top-five and account concentration is total valued, nonnegative, non-cash-equivalent positions in the same currency. Duplicate provider asset IDs aggregate across accounts within that currency; equal symbols with different IDs remain distinct. Cash allocation divides reported cash by reported account value in the same currency. Overlap counts distinct accounts; freshness uses 24 hours. Percentages round HALF_UP to two decimals; threshold comparisons currently use rounded percentages. Near-boundary differences below display precision therefore do not trigger an alert.

Demo reconciliation: USD holdings 103,500 + cash 7,000 = account values 110,500. CAD holdings 12,000 + cash 3,000 = 15,000. Holdings weights are aggregate asset weights, so repeated rows should not be summed. Account values can differ from eligible holdings because cash, shorts, unsupported instruments and unavailable data are excluded. No FX conversion or sector/performance estimates are invented. Regression coverage includes decimals, duplicates, separate currencies, missing values, shorts, cash, zero values and empty portfolios.

## Security and integration findings

State is random, session-bound, expiring and single-use; PKCE uses S256. Session ID rotates at callback. CSRF is enabled for mutations; no cross-origin permission is configured. Account identifiers are discovered using the session bearer token, never accepted as client-selected upstream paths. Tokens stay on the backend. No trading route exists, only read scope is requested, and provider data methods use GET.

OAuth endpoints, Basic token authentication, PKCE and read scope were compared with [official SnapTrade OAuth documentation](https://github.com/passiv/snaptrade-sdks/blob/master/docs/oauth-apps.md). The live branch calls SnapTrade, never demo fixtures. Automated tests mock upstream services; they are not evidence of actual consent, revocation, refresh rotation or real brokerage data. Prior documentation refers to a user-observed live screenshot; that evidence was not independently reproduced in this audit. API connection and test OAuth access must not be described as production brokerage verification.

Tokens are plaintext objects in volatile server session memory, not encrypted persistent records. No token persistence or shared-session support exists. This is a limitation against SnapTrade's encrypted-storage guidance; production credential-storage review remains a blocker. Logout invalidates the session; disconnect revokes the current refresh token before invalidation, preserving the session if revoke fails. Provider-side records and other grants require management in SnapTrade. Logs contain no intentional credential logging, but infrastructure access logs must redact OAuth callback query strings. Generic API errors omit stack traces and upstream response bodies.

## Outstanding blockers and manual configuration

1. Rotate the exposed Neon password, update local/hosting secrets, and review any copies/history before sharing. Removing .env.example values does not revoke them.
2. Complete backend dependency and container scanning with an up-to-date vulnerability database. Review filesystem scan findings and scan actual Git history once available.
3. Resolve encrypted credential-storage requirements before enabling real production brokerage access. Single-instance, session-only operation loses sessions on restart and cannot coordinate refresh across replicas.
4. Confirm SnapTrade test versus production app, approval and billing status; test real consent denial, token expiry, revoked grant, reconnect, empty accounts and partial outages. Do not run billable refresh operations.
5. Configure Neon TLS credentials, Render prod variables, canonical HTTPS origin and exact SnapTrade callback. Configure Vercel API proxy if using split hosting. No host-specific URLs are hardcoded.
6. Verify public proxy Set-Cookie forwarding, no-store responses, CSRF rejection, HTTPS and OAuth session continuity. Check rate limiting behind the hosting proxy; current in-memory per-IP limiter can group users behind a shared proxy.
7. Refresh re-reads the application endpoint but the backend has a 30-second cache; SnapTrade may return daily cached data. It does not request a paid brokerage refresh. A cached session can display data for up to that cache interval after external revocation.
8. Browser JSON amounts use floating point for presentation; exact backend calculations do not guarantee arbitrary-size display accuracy. Unknown/unsupported instrument shapes and pagination changes need provider contract tests before launch.

## Deployment and submission checklist

Follow [deployment runbook](docs/deployment.md). Dockerfile runs as non-root and bundles the existing frontend; Flyway migrations run on startup. Render readiness is /actuator/health/readiness. CI covers backend, frontend, E2E and configured scanners; CI itself has not run on GitHub.

- [x] Preserve design and existing functionality; capture actual demo screenshots.
- [x] Run local checks and document failures honestly.
- [x] Label synthetic and unverified provider provenance.
- [x] Prepare environment, Docker, Render, Vercel and CI configuration.
- [ ] Rotate exposed credential and clear security blockers.
- [ ] Complete backend/container/history scans.
- [ ] Confirm live OAuth lifecycle and data provenance.
- [ ] Deploy without paid upgrades and smoke-test public recruiter journey.
- [ ] Add verified public URL and deployment evidence to README.
