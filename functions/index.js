const { onRequest } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const admin = require("firebase-admin");

admin.initializeApp();

const YOUTUBE_API_KEY = defineSecret("YOUTUBE_API_KEY");

/**
 * Server-side YouTube Data API v3 proxy.
 *
 * Security:
 * - Reads `YOUTUBE_API_KEY` strictly from Firebase Secret Manager (never sent to the APK).
 * - Requires a valid Firebase Auth ID token (`Authorization: Bearer <token>`).
 * - Returns only embeddable YouTube video search snippets.
 */
exports.searchYouTube = onRequest(
  {
    region: "asia-south1",
    secrets: [YOUTUBE_API_KEY],
    maxInstances: 10,
    timeoutSeconds: 15,
    cors: false,
  },
  async (req, res) => {
    if (req.method !== "GET") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }

    const authHeader = String(req.headers.authorization || "");
    if (!authHeader.startsWith("Bearer ")) {
      res.status(401).json({ error: "Authentication required" });
      return;
    }

    const idToken = authHeader.slice("Bearer ".length).trim();
    if (!idToken) {
      res.status(401).json({ error: "Authentication required" });
      return;
    }

    try {
      await admin.auth().verifyIdToken(idToken);
    } catch (_err) {
      res.status(401).json({ error: "Invalid or expired auth token" });
      return;
    }

    const rawQuery = typeof req.query.q === "string" ? req.query.q.trim() : "";
    if (!rawQuery || rawQuery.length > 120) {
      res.status(400).json({ error: "Query must be between 1 and 120 characters" });
      return;
    }

    const parsedMax = Number.parseInt(String(req.query.maxResults || "20"), 10);
    const maxResults = Number.isFinite(parsedMax)
      ? Math.min(25, Math.max(1, parsedMax))
      : 20;

    const apiKey = YOUTUBE_API_KEY.value();
    if (!apiKey) {
      res.status(503).json({ error: "Server secret YOUTUBE_API_KEY is not configured" });
      return;
    }

    const ytUrl = new URL("https://www.googleapis.com/youtube/v3/search");
    ytUrl.searchParams.set("part", "snippet");
    ytUrl.searchParams.set("type", "video");
    ytUrl.searchParams.set("videoEmbeddable", "true");
    ytUrl.searchParams.set("safeSearch", "moderate");
    ytUrl.searchParams.set("maxResults", String(maxResults));
    ytUrl.searchParams.set("q", rawQuery);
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
        res.status(ytRes.status).json({ error: reason });
        return;
      }

      const items = Array.isArray(data.items)
        ? data.items.map((item) => ({
            id: { videoId: item?.id?.videoId || "" },
            snippet: {
              title: item?.snippet?.title || "",
              channelTitle: item?.snippet?.channelTitle || "",
              publishedAt: item?.snippet?.publishedAt || "",
              description: item?.snippet?.description || "",
              thumbnails: item?.snippet?.thumbnails || {},
            },
          }))
        : [];

      res.status(200).json({ items });
    } catch (_err) {
      res.status(502).json({ error: "Failed to reach YouTube Data API" });
    }
  }
);
