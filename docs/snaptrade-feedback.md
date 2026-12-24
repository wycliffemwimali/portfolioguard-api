# Observed developer experience

These are documentation/public metadata observations, not claims from authenticated API use.

- The OAuth guide clearly distinguishes consumer-key integration from confidential OAuth app credentials. This prevented using the supplied Commercial test identifier as an assumed OAuth client ID.
- Public discovery exposed the exact token/revocation trailing slashes and advertised S256/client authentication methods, making a Java WebClient implementation possible without inventing endpoints.
- The canonical account response is now a kind-discriminated `results` object, and positions use an instrument union with decimal strings. Older-style assumptions about symbol objects would be unsafe. The guide and reference provide useful migration cues; a small versioned JSON fixture per instrument kind would improve adapter testing.
- The guide explicitly documents rotating refresh tokens and concurrency ownership. A Java sample demonstrating session-independent transactional rotation would help teams using Spring.
- The guide has no userinfo endpoint and advises optional OIDC claims only when needed. Requesting read alone reduces identity data retained by this project.
- The OpenAPI download was interrupted twice in this environment before a successful complete transfer. This is an observed local network limitation, not evidence of a SnapTrade reliability issue.
- Dashboard HTML requires an interactive authenticated session; public fetch did not expose OAuth app configuration. No dashboard registration or production approval has been asserted.

Next feedback after live testing: record actual consent UX, sandbox account shapes, stale data/disabled connection behavior, refresh rotation and revocation outcomes. Do not fill those observations in until tested.

## Initial integration observation — 2026-12-24

The user completed local OAuth and shared the populated live dashboard. The UI displayed accounts and holdings through the documented adapters. The screenshot revealed an application-side UX defect: explanations displayed stable provider IDs instead of symbols. Preserve stable IDs for calculation identity, but render human-readable symbols in explanations. This is feedback on PortfolioGuard's mapping, not a SnapTrade API defect. Refresh/revocation and consent-screen UX still require explicit observation.
