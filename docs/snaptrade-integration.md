# SnapTrade integration contract

Contracts checked against official docs and public discovery on 2026-12-23. On 2026-12-24, the user completed local authorization and shared a populated live-workspace screenshot. This is user-observed evidence of the initial grant and provider-backed account/position retrieval, not a recorded HTTP trace or proof of live refresh/revocation behavior.

Sources:
- https://docs.snaptrade.com/docs/oauth-apps
- https://api.snaptrade.com/.well-known/oauth-authorization-server
- https://docs.snaptrade.com/openapi.yaml
- https://docs.snaptrade.com/reference/Account%20Information/AccountInformation_getAllAccountPositions

Discovery returned authorization `https://dashboard.snaptrade.com/oauth/authorize`, token `/oauth/token/`, and revocation `/oauth/revoke_token/` at `https://api.snaptrade.com`. It advertised code flow, S256 and client_secret_basic (among other methods). These exact verified endpoints are pinned in the adapter; discovery is not fetched on every login.

The backend requests only `read`: no identity linking, email, userinfo, trading or webhooks. It creates a session-local authorization with ten-minute state/PKCE expiry. Callback consumes the attempt before examining errors, rotates the session ID after exchange, and retains tokens server-side. Form-encoded code exchange uses Basic client authentication, the exact redirect URI and PKCE verifier. No Commercial signature parameters accompany Bearer API calls.

Refresh runs within the session lock and atomically replaces tokens and expiry. One refresh/retry is allowed after 401. invalid_grant clears authorization; transient failures retain it. This coordination is valid only on one application instance. Disconnect locks the same session, revokes the current refresh token and only then clears local data.

Verified read contracts:
- `GET /accounts/all` → `results`, select `kind=investment`.
- `GET /accounts/{accountId}/balances/v2` → `net_value`, cash array, `data_freshness.as_of`.
- `GET /accounts/{accountId}/positions/all` → `results`, instrument union, decimal strings for units, price and per-unit cost_basis.

Only server-discovered UUIDs are used as account path parameters. There is no client-supplied account endpoint. No consumer key, userSecret, or userId is sent. Tokens never appear in browser storage, redirects or responses.

Valuation supports simple stock/ETF/fund/crypto instruments. Derivatives and bonds require semantics beyond units × price and remain unvalued. Cash equivalents are not counted again in long-holdings concentration. No FX conversion or forced brokerage refresh is made. Partial account failures are visible.

Brokerage management links to the SnapTrade Personal dashboard. The public guide directs OAuth users there to add, repair or remove connections. The app does not call Commercial user registration or connection-portal operations.

Manual acceptance: verify client ID, configure secrets locally, connect sandbox in Personal, consent, inspect account display without exposing tokens, test denial, expiry, rotation, logout and revocation. Test-app user limits and production approval apply; confirm dashboard entitlements before sharing widely.
