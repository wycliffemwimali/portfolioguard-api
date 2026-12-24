# Security and privacy

Implemented: random expiring OAuth state, S256 PKCE, one-time callback attempt consumption, optional issuer matching, session ID rotation, backend-only tokens, HttpOnly SameSite=Lax cookies, Secure cookies in prod, Spring CSRF for mutations, no cross-origin permission, CSP, no-store responses, sanitized errors, generated correlation IDs, request limiting and ownership by session-derived provider authorization.

Session data is held in memory, not persisted to disk or browser storage. No encryption-at-rest implementation is claimed. Tokens are not intentionally logged. Provider exception bodies are not returned to clients. Reverse-proxy access logs must redact callback query strings (authorization codes).

Read-only routes return portfolio data only for the current session. The browser cannot provide a provider account ID. Demo is explicitly public and synthetic. POST logout clears session data; POST disconnect revokes this session's refresh token before deletion. A failed revoke is surfaced. Dashboard-wide grant revocation remains available at SnapTrade.

Production must use the canonical Render HTTPS origin; set prod profile, exact HTTPS redirect and matching FRONTEND_URL. Do not mix a Vercel-host cookie with a direct Render callback. Do not trust arbitrary forwarded IP headers. Current limiter uses socket peer IP, so proxy deployment may share a limit among clients; replace with trusted ingress rate limiting before wider use.

Remaining hardening: persistent encrypted grants if durability is added, complete audit event logging, multi-instance coordination, richer rate limiting, automated retention jobs, dependency scan review, session fixation/CSRF browser acceptance, comprehensive threat-model review. Spring Boot 3.5.16 is the final OSS 3.5 release according to Spring; obtain support or plan a supported-major upgrade before long-term production operation.

Threat assumptions: TLS terminates at trusted hosting; host operators can access process memory. CSP allows inline styles for chart rendering. No third-party fonts, analytics or AI calls are required.
