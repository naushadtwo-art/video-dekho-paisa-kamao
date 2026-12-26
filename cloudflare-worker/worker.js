/**
 * Cloudflare Worker — YouTube Data API v3 Secure Proxy (Single File, Zero Dependencies)
 *
 * Setup (Beginner Steps):
 * 1. Cloudflare Dashboard -> Workers & Pages -> Create -> Create Worker -> Deploy
 * 2. Click "Edit code", delete everything, paste THIS ENTIRE FILE, click "Deploy"
 * 3. Go to Worker -> Settings -> Variables and Secrets -> Add:
 *    - Type: Secret
 *    - Variable name: YOUTUBE_API_KEY
 *    - Value: (Your YouTube Data API v3 key)
 *    - Click "Save and deploy"
 * 4. Copy your Worker URL (e.g. https://youtube-proxy.yourname.workers.dev)
 *    and paste it into `SEARCH_PROXY_URL` inside `app/src/main/java/com/example/data/YouTubeApiConfig.kt`.
 */

const DEFAULT_FIREBASE_PROJECT_ID = "video-dekho-paisa-kamao-cf6af";
const GOOGLE_JWKS_URL =
  "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";

// Simple in-memory cache for Google's public signing keys (safe across Worker isolate reuse).
let cachedJwks = null;
let cachedJwksExpiresAt = 0;

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    // Friendly health check when opening the Worker URL directly in a browser
    if (request.method === "GET" && url.pathname === "/" && !url.searchParams.has("q")) {
      return jsonResponse(
        {
          ok: true,
          service: "Video Dekho Paisa Kamao — YouTube Search Proxy",
          youtubeKeyConfigured: Boolean(env && env.YOUTUBE_API_KEY && String(env.YOUTUBE_API_KEY).trim()),
          note: "Is URL ko app ke YouTubeApiConfig.kt me SEARCH_PROXY_URL me paste karein.",
        },
        200
      );
    }

    if (request.method !== "GET") {
      return jsonResponse({ error: "Method not allowed. Use GET." }, 405);
    }

    // 1. Check server secret YOUTUBE_API_KEY
    const apiKey = env && env.YOUTUBE_API_KEY ? String(env.YOUTUBE_API_KEY).trim() : "";
    if (!apiKey) {
      return jsonResponse(
        { error: "Server secret YOUTUBE_API_KEY is not configured in Cloudflare." },
        503
      );
    }

    // 2. Verify Firebase Auth ID token from the Android app (prevents public abuse of your quota)
    const authHeader = String(request.headers.get("Authorization") || "");
    if (!authHeader.startsWith("Bearer ")) {
      return jsonResponse({ error: "Authentication required" }, 401);
    }
    const idToken = authHeader.slice("Bearer ".length).trim();
    const projectId =
      env && env.FIREBASE_PROJECT_ID
        ? String(env.FIREBASE_PROJECT_ID).trim()
        : DEFAULT_FIREBASE_PROJECT_ID;

    const isTokenValid = await verifyFirebaseIdToken(idToken, projectId);
    if (!isTokenValid) {
      return jsonResponse({ error: "Invalid or expired Firebase auth token" }, 401);
    }

    // 3. Validate search parameters
    const rawQuery = String(url.searchParams.get("q") || "").trim();
    if (!rawQuery || rawQuery.length > 120) {
      return jsonResponse({ error: "Query must be between 1 and 120 characters." }, 400);
    }

    const parsedMax = Number.parseInt(String(url.searchParams.get("maxResults") || "20"), 10);
    const maxResults = Number.isFinite(parsedMax)
      ? Math.min(25, Math.max(1, parsedMax))
      : 20;
    const rawPageToken = String(url.searchParams.get("pageToken") || "").trim();

    // 4. Call YouTube Data API v3 strictly from Cloudflare's server
    const ytUrl = new URL("https://www.googleapis.com/youtube/v3/search");
    ytUrl.searchParams.set("part", "snippet");
    ytUrl.searchParams.set("type", "video");
    ytUrl.searchParams.set("videoEmbeddable", "true");
    ytUrl.searchParams.set("safeSearch", "moderate");
    ytUrl.searchParams.set("maxResults", String(maxResults));
    ytUrl.searchParams.set("q", rawQuery);
    if (rawPageToken && rawPageToken.length <= 64) {
      ytUrl.searchParams.set("pageToken", rawPageToken);
    }
    ytUrl.searchParams.set("key", apiKey);

    try {
      const ytRes = await fetch(ytUrl.toString(), { method: "GET" });
      const data = await ytRes.json();

      if (!ytRes.ok) {
        const reason =
          data &&
          data.error &&
          Array.isArray(data.error.errors) &&
          data.error.errors[0] &&
          data.error.errors[0].reason
            ? String(data.error.errors[0].reason)
            : "youtube_error";
        return jsonResponse({ error: reason }, ytRes.status);
      }

      const items = Array.isArray(data && data.items)
        ? data.items.map((item) => ({
            id: { videoId: (item && item.id && item.id.videoId) || "" },
            snippet: {
              title: (item && item.snippet && item.snippet.title) || "",
              channelTitle: (item && item.snippet && item.snippet.channelTitle) || "",
              publishedAt: (item && item.snippet && item.snippet.publishedAt) || "",
              description: (item && item.snippet && item.snippet.description) || "",
              thumbnails: (item && item.snippet && item.snippet.thumbnails) || {},
            },
          }))
        : [];
      const nextPageToken =
        data && typeof data.nextPageToken === "string" ? data.nextPageToken.trim() : "";

      return jsonResponse({ items, nextPageToken }, 200, {
        "Cache-Control": "public, max-age=60",
      });
    } catch (_err) {
      return jsonResponse({ error: "Failed to reach YouTube Data API." }, 502);
    }
  },
};

function jsonResponse(body, status, extraHeaders = {}) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "X-Content-Type-Options": "nosniff",
      ...extraHeaders,
    },
  });
}

function base64UrlToBytes(input) {
  const normalized = input.replace(/-/g, "+").replace(/_/g, "/");
  const padding = normalized.length % 4 === 0 ? "" : "=".repeat(4 - (normalized.length % 4));
  const binary = atob(normalized + padding);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i += 1) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

function decodeJwtPart(part) {
  const bytes = base64UrlToBytes(part);
  const text = new TextDecoder().decode(bytes);
  return JSON.parse(text);
}

async function getGoogleJwks() {
  const now = Date.now();
  if (cachedJwks && now < cachedJwksExpiresAt) {
    return cachedJwks;
  }

  const res = await fetch(GOOGLE_JWKS_URL);
  if (!res.ok) {
    throw new Error("Unable to fetch Google JWKS");
  }

  const cacheControl = res.headers.get("Cache-Control") || "";
  const maxAgeMatch = cacheControl.match(/max-age=(\d+)/i);
  const ttlMs = maxAgeMatch ? Math.max(60, Number.parseInt(maxAgeMatch[1], 10)) * 1000 : 3600 * 1000;

  const jwks = await res.json();
  if (!jwks || !Array.isArray(jwks.keys)) {
    throw new Error("Invalid JWKS format");
  }

  cachedJwks = jwks.keys;
  cachedJwksExpiresAt = now + ttlMs;
  return cachedJwks;
}

async function verifyFirebaseIdToken(token, projectId) {
  try {
    if (!token || !projectId) return false;
    const parts = token.split(".");
    if (parts.length !== 3) return false;

    const header = decodeJwtPart(parts[0]);
    const payload = decodeJwtPart(parts[1]);

    if (!header || header.alg !== "RS256" || typeof header.kid !== "string" || !header.kid) {
      return false;
    }

    const nowSec = Math.floor(Date.now() / 1000);
    const expectedIssuer = `https://securetoken.google.com/${projectId}`;

    if (payload.iss !== expectedIssuer) return false;
    if (payload.aud !== projectId) return false;
    if (typeof payload.sub !== "string" || payload.sub.length === 0 || payload.sub.length > 128) {
      return false;
    }
    if (typeof payload.exp !== "number" || payload.exp <= nowSec) return false;
    if (typeof payload.iat !== "number" || payload.iat > nowSec + 60) return false;

    const keys = await getGoogleJwks();
    const jwk = keys.find((k) => k.kid === header.kid);
    if (!jwk) return false;

    const cryptoKey = await crypto.subtle.importKey(
      "jwk",
      jwk,
      { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
      false,
      ["verify"]
    );

    const signedData = new TextEncoder().encode(`${parts[0]}.${parts[1]}`);
    const signatureBytes = base64UrlToBytes(parts[2]);

    return await crypto.subtle.verify(
      "RSASSA-PKCS1-v1_5",
      cryptoKey,
      signatureBytes,
      signedData
    );
  } catch (_err) {
    return false;
  }
}
