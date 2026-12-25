package com.example.model

/**
 * Result item returned by YouTube Data API v3 search endpoint.
 */
data class YouTubeVideoResult(
    val videoId: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String,
    val publishedAt: String = "",
    val description: String = "",
)

/**
 * UI state for the Home YouTube video search section.
 */
sealed class YouTubeSearchUiState {
    data object Idle : YouTubeSearchUiState()
    data class Loading(val query: String) : YouTubeSearchUiState()
    data class Success(
        val query: String,
        val videos: List<YouTubeVideoResult>,
    ) : YouTubeSearchUiState()
    data class Empty(val query: String) : YouTubeSearchUiState()
    data class Error(
        val query: String,
        val message: String,
        val canRetry: Boolean = true,
    ) : YouTubeSearchUiState()
}

/**
 * Coin reward policy for active YouTube in-app playback time.
 * Displays coins ONLY (no rupee conversion outside Withdrawal page).
 */
object YouTubeWatchCoinPolicy {
    const val SECONDS_PER_COIN = 10
    const val COINS_PER_STEP = 1

    fun coinsEarnedForSeconds(watchedSeconds: Int): Int {
        if (watchedSeconds < SECONDS_PER_COIN) return 0
        return (watchedSeconds / SECONDS_PER_COIN) * COINS_PER_STEP
    }

    fun formatDuration(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return "%02d:%02d".format(mins, secs)
    }
}
