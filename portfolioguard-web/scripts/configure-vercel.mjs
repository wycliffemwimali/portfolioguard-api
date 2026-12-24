import { readFileSync, writeFileSync } from "node:fs";
const origin = new URL(process.env.API_ORIGIN || "");
if (origin.protocol !== "https:" || origin.username || origin.password || origin.pathname !== "/" || origin.search || origin.hash) {
  throw new Error("API_ORIGIN must be the HTTPS backend origin, with no credentials, path or query");
}
const config = JSON.parse(readFileSync(new URL("../vercel.json", import.meta.url)));
config.rewrites = [
  { source: "/api/:path*", destination: origin.origin + "/api/:path*" },
  { source: "/app/:path*", destination: "/index.html" },
];
writeFileSync(new URL("../vercel.generated.json", import.meta.url), JSON.stringify(config, null, 2) + "\n");
