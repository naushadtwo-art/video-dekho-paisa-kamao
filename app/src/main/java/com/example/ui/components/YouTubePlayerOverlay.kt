package com.example.ui.components

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.YouTubeSearchRepository
import com.example.model.YouTubeVideoResult
import com.example.model.YouTubeWatchCoinPolicy
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import kotlinx.coroutines.delay

/**
 * Full-screen in-app player powered strictly by the official YouTube IFrame Player API.
 * - Sends explicit HTTPS origin + strict-origin-when-cross-origin referrer policy to fix Error 153.
 * - Blocks navigation to external YouTube app.
 * - Displays real YouTube/WebView error codes (e.g., 101, 150, 153) when a video fails.
 * - Automatically skips to the next unfailed related video so users never get stuck.
 * - Counts active playback seconds (`YT.PlayerState.PLAYING`) and awards coins only (no rupee text).
 */
@Composable
fun YouTubePlayerOverlay(
    video: YouTubeVideoResult,
    relatedVideos: List<YouTubeVideoResult>,
    userCoins: Int,
    onSelectVideo: (YouTubeVideoResult) -> Unit,
    onAwardWatchCoinStep: (video: YouTubeVideoResult, coinsToAdd: Int) -> Unit,
    onSessionFinished: (video: YouTubeVideoResult, watchedSeconds: Int, earnedCoins: Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var watchedSeconds by remember(video.videoId) { mutableIntStateOf(0) }
    var creditedCoins by remember(video.videoId) { mutableIntStateOf(0) }
    var isPlaying by remember(video.videoId) { mutableStateOf(false) }
    var playerErrorCode by remember(video.videoId) { mutableStateOf<Int?>(null) }
    var autoSkipSecondsLeft by remember(video.videoId) { mutableIntStateOf(0) }
    val relatedListKey = remember(relatedVideos) { relatedVideos.map { it.videoId } }
    var failedVideoIds by remember(relatedListKey) { mutableStateOf<Set<String>>(emptySet()) }

    val latestVideo by rememberUpdatedState(video)
    val latestWatchedSeconds by rememberUpdatedState(watchedSeconds)
    val latestCreditedCoins by rememberUpdatedState(creditedCoins)
    val latestOnAwardStep by rememberUpdatedState(onAwardWatchCoinStep)
    val latestOnSessionFinished by rememberUpdatedState(onSessionFinished)
    val latestOnSelectVideo by rememberUpdatedState(onSelectVideo)

    val hasEmbedError = playerErrorCode != null || !YouTubeSearchRepository.isValidYouTubeVideoId(video.videoId)

    val nextPlayableVideo = remember(video.videoId, relatedVideos, failedVideoIds) {
        findNextPlayableVideo(
            currentVideoId = video.videoId,
            relatedVideos = relatedVideos,
            failedVideoIds = failedVideoIds + video.videoId,
        )
    }

    // Save session history cleanly when leaving or switching videos.
    DisposableEffect(video.videoId) {
        onDispose {
            if (latestWatchedSeconds > 0 || latestCreditedCoins > 0) {
                latestOnSessionFinished(latestVideo, latestWatchedSeconds, latestCreditedCoins)
            }
        }
    }

    // Track ONLY real active playback seconds while YouTube IFrame reports PLAYING (state == 1).
    LaunchedEffect(video.videoId, isPlaying, hasEmbedError) {
        if (!isPlaying || hasEmbedError) return@LaunchedEffect
        while (true) {
            delay(1_000L)
            watchedSeconds += 1
            val totalEarned = YouTubeWatchCoinPolicy.coinsEarnedForSeconds(watchedSeconds)
            val delta = totalEarned - creditedCoins
            if (delta > 0) {
                creditedCoins = totalEarned
                latestOnAwardStep(latestVideo, delta)
            }
        }
    }

    // Automatically move to the next video when the current one fails (after a short 2s pause showing the code).
    LaunchedEffect(video.videoId, hasEmbedError, nextPlayableVideo?.videoId) {
        if (!hasEmbedError) {
            autoSkipSecondsLeft = 0
            return@LaunchedEffect
        }
        val target = nextPlayableVideo ?: run {
            autoSkipSecondsLeft = 0
            return@LaunchedEffect
        }
        autoSkipSecondsLeft = AUTO_SKIP_DELAY_SECONDS
        while (autoSkipSecondsLeft > 0) {
            delay(1_000L)
            autoSkipSecondsLeft -= 1
        }
        latestOnSelectVideo(target)
    }

    BackHandler(onBack = onClose)

    val filteredRelated = remember(video.videoId, relatedVideos) {
        relatedVideos.filter { it.videoId != video.videoId }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("youtube_player_overlay"),
    ) {
        // Top header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0A0A0A))
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("yt_player_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = Color.White,
                )
            }
            Text(
                text = stringResource(R.string.yt_player_header),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.5.dp, GoldBright),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "${userCoins}c",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.Black,
                        modifier = Modifier.testTag("yt_player_user_coins"),
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("yt_player_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.player_close),
                    tint = Color.White,
                )
            }
        }

        // Official 16:9 YouTube IFrame Player
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            if (hasEmbedError) {
                val effectiveCode = playerErrorCode ?: 2
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1A1414))
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                        .testTag("yt_player_error_card"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = Color(0xFFFCA5A5),
                        modifier = Modifier.size(30.dp),
                    )
                    Text(
                        text = formatYouTubePlayerError(effectiveCode),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .testTag("yt_player_error_code"),
                    )
                    if (nextPlayableVideo != null) {
                        Text(
                            text = if (autoSkipSecondsLeft > 0) {
                                "${autoSkipSecondsLeft}s me agla video chal raha hai…"
                            } else {
                                "Agla video chal raha hai…"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = GoldHighlight,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        Button(
                            onClick = { onSelectVideo(nextPlayableVideo) },
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .testTag("yt_player_next_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldBright,
                                contentColor = Color.Black,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Agla Video Chalao",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            )
                        }
                    } else {
                        Text(
                            text = "Is list me koi aur playable video nahi mila. Doosra video search karein.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD1D5DB),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            } else {
                key(video.videoId) {
                    OfficialYouTubeIFrameWebView(
                        videoId = video.videoId,
                        onStateChanged = { playerState ->
                            // Official YT.PlayerState.PLAYING == 1
                            isPlaying = (playerState == 1)
                        },
                        onError = { code ->
                            isPlaying = false
                            failedVideoIds = failedVideoIds + video.videoId
                            playerErrorCode = code
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        // Scrollable video info + live watch-time coin bar + related videos list
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("yt_player_related_list"),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "yt_player_meta") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = video.channelTitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFD1D5DB),
                    )

                    // Coin-only watch-time reward card (NO rupee text)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("yt_player_coin_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D2818)),
                        border = BorderStroke(1.5.dp, Color(0xFF25D366)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.yt_search_coin_rate),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color(0xFF86EFAC),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.PlayCircle else Icons.Rounded.PauseCircle,
                                        contentDescription = null,
                                        tint = if (isPlaying) Color(0xFF25D366) else GoldHighlight,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = if (isPlaying) {
                                            stringResource(R.string.yt_player_playing_hint)
                                        } else {
                                            stringResource(R.string.yt_player_paused_hint)
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Dekha: ${YouTubeWatchCoinPolicy.formatDuration(watchedSeconds)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFE5E7EB),
                                    modifier = Modifier.testTag("yt_player_watched_time"),
                                )
                                Text(
                                    text = "Mile Coin: +$creditedCoins",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = GoldHighlight,
                                    modifier = Modifier.testTag("yt_player_earned_coins"),
                                )
                            }
                        }
                    }
                }
            }

            if (filteredRelated.isNotEmpty()) {
                item(key = "yt_player_more_header") {
                    Text(
                        text = stringResource(R.string.yt_player_more_videos),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = GoldHighlight,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                items(filteredRelated, key = { "rel_${it.videoId}" }) { item ->
                    YouTubeCompactRelatedCard(
                        video = item,
                        onClick = {
                            // Allow manual retry even if a video previously errored.
                            failedVideoIds = failedVideoIds - item.videoId
                            onSelectVideo(item)
                        },
                    )
                }
            }
        }
    }
}

private const val AUTO_SKIP_DELAY_SECONDS = 2

internal fun formatYouTubePlayerError(code: Int): String = when (code) {
    2 -> "Error 2: Galat video ID — ye video nahi chal sakta."
    5 -> "Error 5: Video player load nahi ho paya."
    100 -> "Error 100: Ye video delete ho gaya hai ya private hai."
    101, 150 -> "Error $code: Video malik ne app me play (embed) band rakha hai."
    152, 153 -> "Error $code: YouTube player origin/config error."
    in Int.MIN_VALUE..-1 -> "Error $code: Network ya player page load nahi hua."
    else -> "Error $code: Ye video app ke andar nahi chal sakta."
}

internal fun findNextPlayableVideo(
    currentVideoId: String,
    relatedVideos: List<YouTubeVideoResult>,
    failedVideoIds: Set<String>,
): YouTubeVideoResult? {
    if (relatedVideos.isEmpty()) return null
    val currentIndex = relatedVideos.indexOfFirst { it.videoId == currentVideoId }
    val ordered = if (currentIndex >= 0) {
        relatedVideos.drop(currentIndex + 1) + relatedVideos.take(currentIndex)
    } else {
        relatedVideos
    }
    return ordered.firstOrNull { it.videoId != currentVideoId && it.videoId !in failedVideoIds }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun OfficialYouTubeIFrameWebView(
    videoId: String,
    onStateChanged: (Int) -> Unit,
    onError: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val latestOnStateChanged by rememberUpdatedState(onStateChanged)
    val latestOnError by rememberUpdatedState(onError)
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val appOriginHost = remember(context.packageName) { "${context.packageName}.app".lowercase() }
    val appOriginUrl = remember(appOriginHost) { "https://$appOriginHost" }
    val allowedHosts = remember(appOriginHost) { ALLOWED_YOUTUBE_EMBED_HOSTS + appOriginHost }
    val iframeHtml = remember(videoId, appOriginUrl) {
        buildOfficialYouTubeIFrameHtml(videoId = videoId, originUrl = appOriginUrl)
    }

    DisposableEffect(videoId) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                removeJavascriptInterface("AndroidPlayer")
                loadUrl("about:blank")
                destroy()
            }
            webViewRef = null
        }
    }

    AndroidView(
        modifier = modifier.testTag("official_youtube_webview"),
        factory = { viewContext ->
            WebView(viewContext).apply {
                setBackgroundColor(android.graphics.Color.BLACK)
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    allowFileAccess = false
                    allowContentAccess = false
                }
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean {
                        val host = request?.url?.host?.lowercase().orEmpty()
                        // Strictly keep playback inside the app — block opening external YouTube app.
                        return host !in allowedHosts
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: android.webkit.WebResourceError?,
                    ) {
                        if (request?.isForMainFrame == true) {
                            val code = error?.errorCode ?: -1
                            mainHandler.post { latestOnError(code) }
                        }
                    }
                }
                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun onStateChange(state: Int) {
                            mainHandler.post { latestOnStateChanged(state) }
                        }

                        @JavascriptInterface
                        fun onPlayerError(code: Int) {
                            if (code != 0) {
                                mainHandler.post { latestOnError(code) }
                            }
                        }
                    },
                    "AndroidPlayer",
                )
                loadDataWithBaseURL(
                    "$appOriginUrl/",
                    iframeHtml,
                    "text/html",
                    "UTF-8",
                    null,
                )
                webViewRef = this
            }
        },
        update = { webView ->
            webViewRef = webView
        },
    )
}

private val ALLOWED_YOUTUBE_EMBED_HOSTS = setOf(
    "www.youtube.com",
    "youtube.com",
    "www.youtube-nocookie.com",
    "youtube-nocookie.com",
)

internal fun buildOfficialYouTubeIFrameHtml(
    videoId: String,
    originUrl: String = "https://com.aistudio.videodekhopaisakamao.kxmpqr.app",
): String {
    val safeVideoId = videoId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
    val safeOrigin = originUrl.trimEnd('/')
    val encodedOrigin = java.net.URLEncoder.encode(safeOrigin, "UTF-8")
    val embedSrc =
        "https://www.youtube.com/embed/$safeVideoId?enablejsapi=1&playsinline=1&rel=0&modestbranding=1&autoplay=1&fs=1&origin=$encodedOrigin"
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
          <meta name="referrer" content="strict-origin-when-cross-origin">
          <style>
            html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #000000; overflow: hidden; }
            #player { width: 100%; height: 100%; border: 0; }
          </style>
        </head>
        <body>
          <iframe
            id="player"
            src="$embedSrc"
            referrerpolicy="strict-origin-when-cross-origin"
            allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
            allowfullscreen
            frameborder="0">
          </iframe>
          <script src="https://www.youtube.com/iframe_api"></script>
          <script>
            var player;
            function onYouTubeIframeAPIReady() {
              try {
                player = new YT.Player('player', {
                  events: {
                    'onStateChange': function(event) {
                      if (window.AndroidPlayer && window.AndroidPlayer.onStateChange) {
                        window.AndroidPlayer.onStateChange(event.data);
                      }
                    },
                    'onError': function(event) {
                      if (window.AndroidPlayer && window.AndroidPlayer.onPlayerError) {
                        window.AndroidPlayer.onPlayerError(event.data);
                      }
                    }
                  }
                });
              } catch (e) {
                if (window.AndroidPlayer && window.AndroidPlayer.onPlayerError) {
                  window.AndroidPlayer.onPlayerError(5);
                }
              }
            }
          </script>
        </body>
        </html>
    """.trimIndent()
}
