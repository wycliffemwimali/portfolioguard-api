import { useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import {
  ShieldCheck,
  ArrowUpRight,
  LayoutDashboard,
  Layers3,
  ScanLine,
  Link2,
  Settings,
  RefreshCw,
  Sun,
  Moon,
  ArrowRight,
  LockKeyhole,
  ChevronRight,
  Search,
  TriangleAlert,
} from "lucide-react";
import { PieChart, Pie, Cell, ResponsiveContainer, Tooltip } from "recharts";
import { getPortfolio, money, mutate } from "./services/api";
const palette = [
  "#137965",
  "#78b9a6",
  "#a8c9e5",
  "#e6c686",
  "#9b9dc7",
  "#d5dfdc",
];
const nav = [
  ["Overview", LayoutDashboard],
  ["Holdings", Layers3],
  ["Risk Analysis", ScanLine],
  ["Connections", Link2],
  ["Settings", Settings],
] as const;
export default function App() {
  const loc = useLocation();
  const demo = new URLSearchParams(loc.search).get("demo") === "true";
  const [dark, setDark] = useState(false);
  const [page, setPage] = useState("Overview");
  const [search, setSearch] = useState("");
  const [currency, setCurrency] = useState("USD");
  const [account, setAccount] = useState("All accounts");
  const [sort, setSort] = useState("value");
  const [threshold, setThreshold] = useState(25);
  const [actionError, setActionError] = useState("");
  const app = loc.pathname.startsWith("/app");
  const query = useQuery({
    queryKey: ["portfolio", demo, threshold],
    queryFn: () => getPortfolio(demo, threshold),
    enabled: app,
  });
  const data = query.data;
  const p = data?.portfolio;
  const holdings =
    p?.holdings
      .filter(
        (h) =>
          (h.currency ?? "Unknown") === currency &&
          (account === "All accounts" || h.accountId === account) &&
          `${h.symbol} ${h.name}`.toLowerCase().includes(search.toLowerCase()),
      )
      .sort((a, b) =>
        sort === "symbol"
          ? a.symbol.localeCompare(b.symbol)
          : (b.value ?? -Infinity) - (a.value ?? -Infinity),
      ) ?? [];
  const currencies = [
    ...new Set([
      currency,
      ...(p?.accounts.map((a) => a.currency ?? "Unknown") ?? []),
      ...(p?.holdings.map((h) => h.currency ?? "Unknown") ?? []),
    ]),
  ];
  const allocation = Object.entries(data?.analysis.weights ?? {})
    .filter(([key]) => key.startsWith(currency + ":"))
    .sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0]))
    .map(([key, value]) => {
      const holding = p?.holdings.find(
        (h) => `${h.currency}:${h.assetId}` === key,
      );
      return {
        key,
        value,
        name: holding ? `${holding.symbol} · ${holding.name}` : "Unnamed asset",
      };
    });
  const totals = p?.accounts.filter((a) => a.currency === currency);
  const total =
    totals?.length && totals.every((a) => a.value !== null)
      ? totals.reduce((n, a) => n + (a.value ?? 0), 0)
      : null;
  const cash =
    p &&
    p.accounts.length > 0 &&
    !p.warnings.some((w) => w.includes("balances unavailable"))
      ? p.accounts.reduce((n, a) => n + (a.cash[currency] ?? 0), 0)
      : null;
  async function disconnect(path: string) {
    try {
      await mutate(path);
      window.location.href = "/";
    } catch (e) {
      setActionError((e as Error).message);
    }
  }
  return (
    <div className={dark ? "theme dark" : "theme"}>
      {!app ? (
        <>
          <header className="landing-nav">
            <Link className="brand" to="/">
              <ShieldCheck />
              PortfolioGuard<span className="beta">BETA</span>
            </Link>
            <div>
              <button
                className="icon"
                aria-label="Toggle theme"
                onClick={() => setDark(!dark)}
              >
                {dark ? <Sun /> : <Moon />}
              </button>
              <Link to="/app?demo=true">
                Explore demo <ArrowUpRight size={15} />
              </Link>
            </div>
          </header>
          <main className="landing">
            {new URLSearchParams(loc.search).get("auth") === "denied" && (
              <p role="alert">
                Authorization was cancelled. Try connecting again or explore the
                demo.
              </p>
            )}
            <div className="eyebrow">
              <span className="dot" /> YOUR PORTFOLIO. THE WHOLE PICTURE.
            </div>
            <h1>
              More accounts.
              <br />
              Less uncertainty.
            </h1>
            <p className="intro">
              See your investments together. Understand where risk adds up. Stay
              connected to what you own.
            </p>
            <div className="actions">
              <a className="button primary" href="/api/auth/snaptrade">
                Connect with SnapTrade <ArrowRight size={18} />
              </a>
              <Link className="button" to="/app?demo=true">
                Explore Demo <ArrowUpRight size={18} />
              </Link>
            </div>
            <p className="quiet">
              <LockKeyhole size={14} /> Read-only access · No trading
              permissions
            </p>
            <section className="preview">
              <div>
                <span className="eyebrow">A CLEARER PERSPECTIVE</span>
                <h2>
                  Know what’s behind
                  <br />
                  your portfolio.
                </h2>
                <p>
                  One view of holdings, connections, and concentration. Every
                  flag comes with an explanation.
                </p>
                <Link to="/app?demo=true">
                  Take a look inside <ArrowRight size={16} />
                </Link>
              </div>
              <div className="preview-card">
                <span>Illustrative demo · USD</span>
                <h2>$110,500.00</h2>
                <div className="allocation-bar">
                  <i />
                  <i />
                  <i />
                </div>
                <p>
                  <span className="dot" /> Portfolio visibility, across 3
                  accounts
                </p>
                <div className="notice">
                  <TriangleAlert size={18} /> Two accounts. The same underlying
                  asset.
                </div>
              </div>
            </section>
            <section className="features">
              {[
                [
                  "01",
                  "Connected, not complicated",
                  "SnapTrade connects your existing brokerage accounts. Your credentials stay with your provider.",
                ],
                [
                  "02",
                  "Risk you can explain",
                  "Transparent concentration rules show where your holdings overlap and where exposure accumulates.",
                ],
                [
                  "03",
                  "Your data, your control",
                  "Read-only permissions. Backend-only tokens. Disconnect access whenever you choose.",
                ],
              ].map(([n, t, d]) => (
                <article key={n}>
                  <span>{n}</span>
                  <h3>{t}</h3>
                  <p>{d}</p>
                </article>
              ))}
            </section>
            <footer>
              Powered by SnapTrade{" "}
              <span>Portfolio analytics, not investment advice.</span>
            </footer>
          </main>
        </>
      ) : (
        <div className="shell">
          <aside>
            <Link className="brand" to="/">
              <ShieldCheck />
              PortfolioGuard
            </Link>
            <p className="nav-label">WORKSPACE</p>
            <nav>
              {nav.map(([name, Icon]) => (
                <button
                  key={name}
                  className={page === name ? "selected" : ""}
                  aria-current={page === name ? "page" : undefined}
                  onClick={() => setPage(name)}
                >
                  <Icon size={19} />
                  {name}
                  {page === name && <ChevronRight size={16} />}
                </button>
              ))}
            </nav>
            <div className="sidebar-bottom">
              <div className="guard">
                <ShieldCheck />
                <strong>Read-only by design</strong>
                <p>Your portfolio stays in your hands.</p>
              </div>
              <Link to="/">← Back to home</Link>
            </div>
          </aside>
          <div className="workspace">
            <header className="topbar">
              <span>
                Workspace <ChevronRight size={14} /> <strong>{page}</strong>
              </span>
              <div>
                <span className="pill">
                  {demo ? "DEMO WORKSPACE" : "SNAPTRADE API"}
                </span>
                <button
                  className="icon"
                  aria-label="Toggle theme"
                  onClick={() => setDark(!dark)}
                >
                  {dark ? <Sun size={18} /> : <Moon size={18} />}
                </button>
                <span className="avatar">PG</span>
              </div>
            </header>
            <main className="dashboard">
              {demo && (
                <div className="demo-banner">
                  <span>
                    <strong>A portfolio you can explore.</strong> All data is
                    synthetic. Try filters and risk settings.
                  </span>
                  <a href="/api/auth/snaptrade">
                    Connect your own <ArrowUpRight size={14} />
                  </a>
                </div>
              )}
              <div className="page-title">
                <div>
                  <span className="eyebrow">YOUR INVESTMENT PICTURE</span>
                  <h1>{page === "Overview" ? "Portfolio overview" : page}</h1>
                  <p>Clarity across accounts. Confidence in what you know.</p>
                </div>
                <button
                  className="button"
                  disabled={query.isFetching}
                  onClick={() => query.refetch()}
                >
                  <RefreshCw
                    size={16}
                    className={query.isFetching ? "spin" : ""}
                  />{" "}
                  {query.isFetching ? "Refreshing" : "Refresh data"}
                </button>
              </div>
              {query.isPending ? (
                <div className="skeleton" aria-label="Loading portfolio">
                  Loading your portfolio…
                </div>
              ) : query.isError ? (
                <section className="panel error" role="alert">
                  <h2>Let’s get you connected</h2>
                  <p>{query.error.message}</p>
                  <a className="button primary" href="/api/auth/snaptrade">
                    Connect with SnapTrade
                  </a>
                  <button className="button" onClick={() => query.refetch()}>
                    Try again
                  </button>
                </section>
              ) : p && data ? (
                <>
                  <div className="toolbar">
                    <label>
                      Currency{" "}
                      <select
                        value={currency}
                        onChange={(e) => setCurrency(e.target.value)}
                      >
                        {currencies.map((c) => (
                          <option key={c}>{c}</option>
                        ))}
                      </select>
                    </label>
                    <span className="quiet">
                      Currencies are never combined · Retrieved{" "}
                      {new Date(p.retrievedAt).toLocaleTimeString()}
                    </span>
                  </div>
                  {p.warnings
                    .filter((w) => !demo)
                    .map((w) => (
                      <div className="notice" key={w}>
                        {w}
                      </div>
                    ))}
                  {(page === "Overview" || page === "Holdings") && (
                    <>
                      <div className="metrics">
                        <article>
                          <span>Account value · {currency}</span>
                          <h2>{money(total, currency)}</h2>
                          <p>Reported account balances</p>
                        </article>
                        <article>
                          <span>Reported cash · {currency}</span>
                          <h2>{money(cash, currency)}</h2>
                          <p>May include unsettled proceeds</p>
                        </article>
                        <article>
                          <span>Positions · {currency}</span>
                          <h2>
                            {
                              p.holdings.filter((h) => h.currency === currency)
                                .length
                            }
                          </h2>
                          <p>Across {p.accounts.length} connected accounts</p>
                        </article>
                        <article>
                          <span>Portfolio observations</span>
                          <h2>
                            {data.analysis.findings.length}
                            <span className="small-tag">Review</span>
                          </h2>
                          <p>Transparent, rule-based analysis</p>
                        </article>
                      </div>
                      {page === "Overview" && (
                        <div className="two-column">
                          <section className="panel">
                            <div className="panel-title">
                              <h2>Asset allocation</h2>
                              <span className="quiet">
                                Valued long holdings · {currency}
                              </span>
                            </div>
                            <div className="chart-row">
                              <ResponsiveContainer width={220} height={235}>
                                <PieChart>
                                  <Pie
                                    isAnimationActive={false}
                                    data={allocation}
                                    dataKey="value"
                                    innerRadius={66}
                                    outerRadius={91}
                                    paddingAngle={3}
                                  >
                                    {allocation.map((item, i) => (
                                      <Cell
                                        key={item.key}
                                        fill={palette[i % palette.length]}
                                      />
                                    ))}
                                  </Pie>
                                  <Tooltip formatter={(v) => `${v}%`} />
                                </PieChart>
                              </ResponsiveContainer>
                              <div className="legend">
                                {allocation.map((item, i) => (
                                  <div key={item.key}>
                                    <i
                                      style={{
                                        background: palette[i % palette.length],
                                      }}
                                    />
                                    <span>{item.name}</span>
                                    <strong>{item.value}%</strong>
                                  </div>
                                ))}
                              </div>
                            </div>
                          </section>
                          <section className="panel">
                            <div className="panel-title">
                              <h2>On your radar</h2>
                              <ScanLine size={18} />
                            </div>
                            {data.analysis.findings
                              .filter((f) => f.explanation.includes(currency))
                              .sort(
                                (a, b) =>
                                  Number(b.severity === "warning") -
                                  Number(a.severity === "warning"),
                              )
                              .slice(0, 2)
                              .map((f, i) => (
                                <div className="finding" key={i}>
                                  <span className="warning-icon">
                                    <TriangleAlert size={18} />
                                  </span>
                                  <div>
                                    <h3>{f.title}</h3>
                                    <p>{f.explanation}</p>
                                  </div>
                                </div>
                              ))}
                            <button
                              className="text-button"
                              onClick={() => setPage("Risk Analysis")}
                            >
                              Explore all observations <ArrowRight size={16} />
                            </button>
                          </section>
                        </div>
                      )}
                      <section className="panel">
                        <div className="panel-title">
                          <h2>
                            {page === "Overview"
                              ? "Your holdings"
                              : "Holdings explorer"}
                          </h2>
                          <span className="quiet">
                            {holdings.length} positions
                          </span>
                        </div>
                        <div className="table-tools">
                          <label className="search">
                            <Search size={16} />
                            <input
                              aria-label="Search holdings"
                              placeholder="Search symbol or company"
                              value={search}
                              onChange={(e) => setSearch(e.target.value)}
                            />
                          </label>
                          <select
                            aria-label="Filter account"
                            value={account}
                            onChange={(e) => setAccount(e.target.value)}
                          >
                            <option>All accounts</option>
                            {p.accounts.map((a) => (
                              <option key={a.id} value={a.id}>
                                {a.name}
                              </option>
                            ))}
                          </select>
                          <select
                            aria-label="Sort holdings"
                            value={sort}
                            onChange={(e) => setSort(e.target.value)}
                          >
                            <option value="value">Value: high to low</option>
                            <option value="symbol">Symbol: A–Z</option>
                          </select>
                        </div>
                        <div className="table-scroll">
                          <table>
                            <thead>
                              <tr>
                                {[
                                  "Asset",
                                  "Account",
                                  "Quantity",
                                  "Price",
                                  "Cost / unit",
                                  "Market value",
                                  "Unrealized P/L",
                                  "Asset weight",
                                ].map((t) => (
                                  <th key={t}>{t}</th>
                                ))}
                              </tr>
                            </thead>
                            <tbody>
                              {holdings.map((h, i) => (
                                <tr key={`${h.assetId}-${h.account}-${i}`}>
                                  <td>
                                    <div className="asset">
                                      <span>{h.symbol.slice(0, 2)}</span>
                                      <div>
                                        <strong>{h.symbol}</strong>
                                        <small>{h.name}</small>
                                      </div>
                                    </div>
                                  </td>
                                  <td>{h.account}</td>
                                  <td>{h.quantity ?? "—"}</td>
                                  <td>{money(h.price, currency)}</td>
                                  <td>{money(h.costBasis, currency)}</td>
                                  <td>
                                    <strong>{money(h.value, currency)}</strong>
                                  </td>
                                  <td
                                    className={
                                      h.gain !== null && h.gain >= 0
                                        ? "positive"
                                        : ""
                                    }
                                  >
                                    {money(h.gain, currency)}
                                  </td>
                                  <td>
                                    {data.analysis.weights[
                                      `${currency}:${h.assetId}`
                                    ] ?? "—"}
                                    %
                                  </td>
                                </tr>
                              ))}
                            </tbody>
                          </table>
                          {!holdings.length && (
                            <p className="empty">
                              No holdings match these filters.
                            </p>
                          )}
                        </div>
                        <p className="table-note">
                          Weights combine the same asset across accounts and
                          exclude cash equivalents, missing valuations, and
                          shorts. The denominator is the sum of eligible
                          position values in the selected currency, not reported
                          account value. Rounded weights may not sum to exactly
                          100%. Derivative valuations are unavailable.
                        </p>
                      </section>
                    </>
                  )}
                  {page === "Risk Analysis" && (
                    <section className="panel">
                      <h2>Understand your exposure</h2>
                      <p className="quiet">
                        Rules describe concentration; they do not recommend
                        trades. Each currency is analyzed separately.
                      </p>
                      {data.analysis.findings.map((f, i) => (
                        <div className="finding" key={i}>
                          <TriangleAlert size={21} />
                          <div>
                            <h3>{f.title}</h3>
                            <p>{f.explanation}</p>
                          </div>
                          <span className="pill">{f.severity}</span>
                        </div>
                      ))}
                      {!data.analysis.findings.length && (
                        <p>No flags for the data and rules available.</p>
                      )}
                    </section>
                  )}
                  {page === "Connections" && (
                    <section className="panel">
                      <div className="panel-title">
                        <h2>Brokerage accounts</h2>
                        <a
                          href="https://dashboard.snaptrade.com/"
                          target="_blank"
                          rel="noreferrer"
                        >
                          Manage in SnapTrade ↗
                        </a>
                      </div>
                      {p.accounts.map((a) => (
                        <div className="connection" key={a.id}>
                          <span className="asset-icon">
                            <Link2 />
                          </span>
                          <div>
                            <h3>{a.name}</h3>
                            <p>
                              Source data:{" "}
                              {a.asOf
                                ? new Date(a.asOf).toLocaleString()
                                : "Unknown"}
                            </p>
                          </div>
                          <span className="pill">{a.status}</span>
                          <strong>
                            {money(a.value, a.currency ?? "Unknown")}
                          </strong>
                        </div>
                      ))}
                      {!p.accounts.length && (
                        <p>
                          No investment accounts shared. Manage connections in
                          SnapTrade, then refresh.
                        </p>
                      )}
                    </section>
                  )}
                  {page === "Settings" && (
                    <section className="panel settings">
                      <h2>Make the rules transparent</h2>
                      <label>
                        Single-asset concentration threshold{" "}
                        <input
                          type="number"
                          min="1"
                          max="100"
                          value={threshold}
                          onChange={(e) => {
                            const n = Number(e.target.value);
                            if (n >= 1 && n <= 100) setThreshold(n);
                          }}
                        />{" "}
                        %
                      </label>
                      <p>
                        Top-five threshold: 70%. Account threshold: 80%. Applied
                        to valued long holdings per currency.
                      </p>
                      <h2>Privacy & access</h2>
                      <p>
                        Portfolio data and tokens live in a server session,
                        expire after inactivity, and are not stored in your
                        browser. Restarting the service requires reconnecting.
                      </p>
                      {demo ? (
                        <p>Demo mode has no authorization to revoke.</p>
                      ) : (
                        <div className="actions">
                          <button
                            className="button"
                            onClick={() => disconnect("/api/auth/logout")}
                          >
                            Log out & clear local data
                          </button>
                          <button
                            className="button danger"
                            onClick={() => disconnect("/api/auth/disconnect")}
                          >
                            Revoke access & delete session
                          </button>
                        </div>
                      )}
                      {actionError && <p role="alert">{actionError}</p>}
                    </section>
                  )}
                  <footer>
                    <span>
                      <ShieldCheck size={14} /> Read-only access, powered by
                      SnapTrade
                    </span>
                    <span>Analytical observations. Not investment advice.</span>
                  </footer>
                </>
              ) : null}
            </main>
          </div>
        </div>
      )}
    </div>
  );
}
