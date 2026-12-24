# Product decisions

**Read-only:** investors need visibility, not another execution surface. The app requests only read permission and has no trade or transfer code.

**Deterministic rules:** concentration and overlap can be explained using the data available. Defaults are illustrative, not suitability judgments. A large ETF allocation is not equivalent to a single-company exposure; asset labels remain visible and no invented sector look-through is used.

**BigDecimal:** decimal inputs and arithmetic remain exact in Java; rounding occurs at percentage presentation boundaries. Currency buckets are never combined without a verified conversion source.

**Demo:** a recruiter can explore the same screens and risk calculations without sharing financial accounts. Every demo workspace is explicitly synthetic. Live OAuth remains a separate acceptance gate.

**Minimal infrastructure:** one service and PostgreSQL are enough. No queues, Redis, Kubernetes or microservices. Session-only grants limit retained data and make first delivery smaller, at the cost of reconnecting after restart.

**Optional AI deferred:** structured deterministic explanations already solve the core problem. A future summarizer must receive minimized metrics, never tokens or account identities, and cannot recommend trades.

**P1 deferred:** no transaction/alert navigation appears until the full feature exists. A concentration observation is not an alert history or a fraud claim.
