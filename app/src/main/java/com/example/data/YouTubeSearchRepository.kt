package com.example.data

import com.example.model.YouTubeVideoResult
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

sealed class YouTubeSearchResponse {
    data class Success(val videos: List<YouTubeVideoResult>) : YouTubeSearchResponse()
    data class Error(val message: String, val canRetry: Boolean = true) : YouTubeSearchResponse()
}

/**
 * Sends YouTube search requests strictly to a backend proxy endpoint (e.g. `functions/index.js`).
 * No YouTube API key is ever read, stored, or transmitted by this Android client.
 */
class YouTubeSearchRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build(),
    private val proxyUrlProvider: () -> String = { YouTubeApiConfig.SEARCH_PROXY_URL },
    private val authTokenProvider: suspend () -> String? = {
        runCatching { Firebase.auth.currentUser?.getIdToken(false)?.await()?.token }.getOrNull()
    },
) {
    suspend fun searchVideos(
        query: String,
        maxResults: Int = DEFAULT_MAX_RESULTS,
    ): YouTubeSearchResponse = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) {
            return@withContext YouTubeSearchResponse.Success(emptyList())
        }

        val proxyUrl = proxyUrlProvider().trim()
        if (!YouTubeApiConfig.isProxyConfigured(proxyUrl)) {
            return@withContext YouTubeSearchResponse.Error(
                message = "Video search abhi band hai — API key APK se hata di gayi hai. Search chalane ke liye server proxy URL set karein.",
                canRetry = false,
            )
        }

        val parsedBaseUrl = proxyUrl.toHttpUrlOrNull()
            ?: return@withContext YouTubeSearchResponse.Error(
                message = "Server proxy URL sahi nahi hai (https:// se shuru hona chahiye).",
                canRetry = false,
            )

        val url = parsedBaseUrl.newBuilder()
            .addQueryParameter("q", cleanQuery)
            .addQueryParameter("type", "video")
            .addQueryParameter("videoEmbeddable", "true")
            .addQueryParameter("maxResults", maxResults.coerceIn(1, 25).toString())
            .build()

        val idToken = runCatching { authTokenProvider() }.getOrNull()?.trim()
        val requestBuilder = Request.Builder()
            .url(url)
            .get()
        if (!idToken.isNullOrEmpty()) {
            requestBuilder.addHeader("Authorization", "Bearer $idToken")
        }

        try {
            client.newCall(requestBuilder.build()).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val userMessage = mapHttpErrorMessage(response.code, bodyString)
                    return@withContext YouTubeSearchResponse.Error(
                        message = userMessage,
                        canRetry = response.code >= 500 || response.code == 429,
                    )
                }
                val videos = parseSearchJson(bodyString)
                YouTubeSearchResponse.Success(videos)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: SocketTimeoutException) {
            YouTubeSearchResponse.Error(
                message = "Server se jawab aane me zyada time lag raha hai. Thodi der baad try karo.",
                canRetry = true,
            )
        } catch (_: UnknownHostException) {
            YouTubeSearchResponse.Error(
                message = "Internet nahi hai ya server connect nahi ho raha. Dobara try karo.",
                canRetry = true,
            )
        } catch (_: IOException) {
            YouTubeSearchResponse.Error(
                message = "Internet nahi hai ya server connect nahi ho raha. Dobara try karo.",
                canRetry = true,
            )
        } catch (_: Exception) {
            YouTubeSearchResponse.Error(
                message = "Video search abhi nahi ho paya. Thodi der baad dobara try karo.",
                canRetry = true,
            )
        }
    }

    companion object {
        const val DEFAULT_MAX_RESULTS = 20

        internal fun mapHttpErrorMessage(code: Int, body: String): String {
            val lowerBody = body.lowercase()
            return when {
                code == 401 ->
                    "Search karne ke liye pehle Google se dobara login karein."
                code == 403 && (lowerBody.contains("quota") || lowerBody.contains("limit")) ->
                    "Aaj ka video search quota khatm ho gaya hai. Kal dobara try karo."
                code == 403 ->
                    "Server par YouTube search permission error hai. Kripya server config check karein."
                code == 404 ->
                    "Video search server nahi mila. Sahi server proxy URL check karein."
                code == 429 ->
                    "Bahut zyada search requests aa gayi hain. Thodi der baad try karo."
                code >= 500 ->
                    "Video search server abhi busy hai. Thodi der baad dobara try karo."
                else ->
                    "Video search abhi nahi ho paya. Thodi der baad dobara try karo."
            }
        }

        internal fun parseSearchJson(rawJson: String): List<YouTubeVideoResult> {
            if (rawJson.isBlank()) return emptyList()
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
            val items = root.optJSONArray("items") ?: return emptyList()
            val results = mutableListOf<YouTubeVideoResult>()

            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val idObj = item.optJSONObject("id") ?: continue
                val videoId = idObj.optString("videoId").trim()
                if (videoId.isEmpty() || !isValidYouTubeVideoId(videoId)) continue

                val snippet = item.optJSONObject("snippet") ?: continue
                val title = decodeHtmlEntities(snippet.optString("title").trim())
                if (title.isEmpty()) continue
                val channel = decodeHtmlEntities(snippet.optString("channelTitle").trim())
                    .ifBlank { "YouTube Channel" }
                val thumbnails = snippet.optJSONObject("thumbnails")
                val thumbnailUrl = thumbnails?.optJSONObject("high")?.optString("url").orEmpty()
                    .ifBlank { thumbnails?.optJSONObject("medium")?.optString("url").orEmpty() }
                    .ifBlank { thumbnails?.optJSONObject("default")?.optString("url").orEmpty() }
                    .ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }

                results.add(
                    YouTubeVideoResult(
                        videoId = videoId,
                        title = title,
                        channelTitle = channel,
                        thumbnailUrl = thumbnailUrl,
                        publishedAt = snippet.optString("publishedAt").trim(),
                        description = decodeHtmlEntities(snippet.optString("description").trim()),
                    ),
                )
            }
            return results
        }

        private val VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{6,20}$")

        fun isValidYouTubeVideoId(videoId: String): Boolean =
            VIDEO_ID_REGEX.matches(videoId.trim())

        internal fun decodeHtmlEntities(input: String): String {
            if (!input.contains('&')) return input
            return input
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&#x27;", "'")
                .replace("&#x2F;", "/")
                .replace("&nbsp;", " ")
        }
    }
}
