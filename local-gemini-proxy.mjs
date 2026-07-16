import { execFileSync } from "node:child_process";
import http from "node:http";
import https from "node:https";
import { HttpsProxyAgent } from "https-proxy-agent";

const PORT = 3002;
const GOOGLE_HOST = "generativelanguage.googleapis.com";

function normalizeProxy(value) {
  if (!value) return undefined;
  const httpsEntry = value.split(";").find((entry) => entry.startsWith("https="));
  const address = (httpsEntry?.slice(6) ?? value).trim();
  return address.includes("://") ? address : `http://${address}`;
}

function getWindowsProxy() {
  if (process.platform !== "win32") return undefined;

  try {
    const output = execFileSync(
      "reg",
      [
        "query",
        "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Internet Settings",
        "/v",
        "ProxyServer",
      ],
      { encoding: "utf8", windowsHide: true },
    );
    return normalizeProxy(output.match(/ProxyServer\s+REG_SZ\s+([^\r\n]+)/)?.[1]);
  } catch {
    return undefined;
  }
}

const proxyUrl =
  normalizeProxy(process.env.HTTPS_PROXY ?? process.env.HTTP_PROXY) ??
  getWindowsProxy();
const agent = proxyUrl ? new HttpsProxyAgent(proxyUrl) : undefined;

const server = http.createServer((request, response) => {
  if (
    request.method !== "POST" ||
    !request.url?.startsWith("/v1beta/models/")
  ) {
    response.writeHead(404).end();
    return;
  }

  const upstream = https.request(
    {
      hostname: GOOGLE_HOST,
      path: request.url,
      method: "POST",
      agent,
      headers: {
        "content-type": request.headers["content-type"] ?? "application/json",
        "x-goog-api-key": request.headers["x-goog-api-key"] ?? "",
      },
      timeout: 20_000,
    },
    (upstreamResponse) => {
      response.writeHead(upstreamResponse.statusCode ?? 502, {
        "content-type":
          upstreamResponse.headers["content-type"] ?? "application/json",
      });
      upstreamResponse.pipe(response);
    },
  );

  upstream.on("timeout", () => {
    upstream.destroy(new Error("Gemini request timed out"));
  });
  upstream.on("error", (error) => {
    console.error("Local Gemini proxy request failed:", error.message);
    if (!response.headersSent) {
      response.writeHead(502, { "content-type": "application/json" });
    }
    response.end(JSON.stringify({ error: "Gemini network request failed" }));
  });
  request.pipe(upstream);
});

server.listen(PORT, "127.0.0.1", () => {
  console.log(
    `Local Gemini proxy listening on http://127.0.0.1:${PORT}${proxyUrl ? " (system proxy enabled)" : ""}`,
  );
});
