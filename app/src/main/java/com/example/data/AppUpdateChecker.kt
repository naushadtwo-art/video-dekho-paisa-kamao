package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object AppUpdateChecker {

    const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/naushadtwo-art/video-dekho-paisa-kamao/releases/latest"
    const val UPDATE_WEBSITE_URL =
        "https://naushadtwo-art.github.io/video-dekho-paisa-kamao/"

    // Matches the current GitHub release tag when BuildConfig.VERSION_NAME uses date/build format.
    const val CURRENT_RELEASE_TAG = "v1.2"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Parses simple numeric release tags such as "v1.2", "V1.2.3", or "2.0".
     * Returns null for blank values or non-semver formats like "29-12-2026 / Build 2".
     */
    fun parseVersionParts(raw: String): List<Int>? {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V").trim()
        if (cleaned.isEmpty() || !cleaned.matches(Regex("""\d+(\.\d+)*"""))) {
            return null
        }
        return cleaned.split('.').mapNotNull { it.toIntOrNull() }.takeIf { it.isNotEmpty() }
    }

    fun isNewerVersion(
        remoteTag: String,
        currentVersionName: String = BuildConfig.VERSION_NAME,
        fallbackCurrentTag: String = CURRENT_RELEASE_TAG,
    ): Boolean {
        val remoteParts = parseVersionParts(remoteTag) ?: return false
        val currentParts = parseVersionParts(currentVersionName)
            ?: parseVersionParts(fallbackCurrentTag)
            ?: return false
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val remote = remoteParts.getOrElse(i) { 0 }
            val current = currentParts.getOrElse(i) { 0 }
            if (remote != current) return remote > current
        }
        return false
    }

    fun extractTagName(jsonBody: String): String? {
        return runCatching {
            JSONObject(jsonBody).optString("tag_name").trim().ifBlank { null }
        }.getOrNull()
    }

    /**
     * Checks GitHub latest release API in the background and returns the remote tag_name
     * only if it is strictly newer than the app's current version.
     */
    suspend fun checkLatestReleaseUpdate(): String? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(LATEST_RELEASE_API_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "VideoDekhoPaisaKamao")
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string().orEmpty()
                val remoteTag = extractTagName(body) ?: return@withContext null
                if (isNewerVersion(remoteTag)) remoteTag else null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    fun openUpdateWebsite(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(UPDATE_WEBSITE_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
