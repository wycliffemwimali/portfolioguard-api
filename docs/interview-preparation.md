# Interview preparation

Start with the customer: multiple accounts can hide repeated exposure. Demonstrate demo mode, search a shared asset, change currencies, and inspect an explanation. Then distinguish synthetic demo from the actual OAuth adapter and its pending live acceptance.

**Why a monolith?** One product, one small team, one deployment. Module boundaries isolate provider integration and deterministic risk without distributed coordination costs.

**Why read only?** The user wants monitoring. Least privilege removes execution risks and makes permission requests easier to understand.

**Explain OAuth:** browser receives only redirects and a session cookie; backend owns state/verifier, exchanges the code with Basic client authentication, stores tokens in memory, rotates session ID and serializes refresh. Read-only permission is not user identity; this version does not infer an account identity from unverified claims.

**Why BigDecimal?** Binary floating point is unsuitable for monetary arithmetic. Parse provider decimal strings directly. Compute independently per currency and round percentages only at presentation.

**Why not VaR/Sharpe/sector scores?** The required price history, methodology and classification are absent. Transparent concentration rules are defensible with current data. An ETF concentration flag is not a look-through holdings analysis.

**Reliability tradeoff:** provider calls have timeouts and bounded refresh replay. Partial accounts can remain visible with warnings. Transient 502/503/504 reads retry once with jitter; token requests never retry blindly. Durable stale snapshots remain future work. Session-only cache avoids duplicate requests for 30 seconds but is not a persistent synchronization system.

**Production tradeoff:** a same-origin Render app avoids cross-site cookies. Free hosting cold starts and ephemeral sessions affect UX. Do not call this fully production-hardened before the documented gates pass.

**What would you improve next?** Live sandbox acceptance first, then durable encrypted grant storage with transactional rotation, ownership tests around persistent data, structured audit events and measured service objectives. Transactions/alerts come after core reliability.

Be candid about AI assistance: explain every implementation choice, reproduce tests, and identify current limitations without implying unmeasured outcomes.
