package com.example.data

/**
 * Client-side configuration for YouTube video search.
 *
 * SECURITY: No YouTube API key is stored in or bundled into this APK.
 * The real `YOUTUBE_API_KEY` stays strictly on the server (Cloudflare Worker
 * Secret via `cloudflare-worker/worker.js`).
 *
 * Once your Cloudflare Worker is deployed, paste its HTTPS URL below
 * (for example: `https://youtube-proxy.yourname.workers.dev`).
 */
object YouTubeApiConfig {
    const val PROXY_URL_PLACEHOLDER = "YAHAN_SERVER_URL_DALO"

    const val SEARCH_PROXY_URL: String = "https://video-dekho-paisa-kamao.naushadtwo.workers.dev/"

    fun isProxyConfigured(url: String = SEARCH_PROXY_URL): Boolean {
        val clean = url.trim()
        return clean.isNotEmpty() &&
            !clean.equals(PROXY_URL_PLACEHOLDER, ignoreCase = true) &&
            clean.startsWith("https://", ignoreCase = true)
    }
}
