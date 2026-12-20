package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import kotlinx.coroutines.delay

/**
 * Interactive 30-second animated APP KI PROMOTION VIDEO card.
 * Cycles through the 3 core slogans and lets anyone download a real 30s MP4
 * to post directly on Facebook, Instagram, and YouTube.
 */
@Composable
fun PromoVideoCard(
    isDownloadingVideo: Boolean,
    downloadProgress: Float,
    savedVideoUri: Uri?,
    onDownloadVideo: () -> Unit,
    onShareSavedVideo: (Uri) -> Unit,
    onOpenPromotionPage: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var isPlaying by remember { mutableStateOf(true) }
    var currentSecond by remember { mutableIntStateOf(0) }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            delay(1000L)
            currentSecond = (currentSecond + 1) % 30
        }
    }

    val slideIndex = when {
        currentSecond < 10 -> 0
        currentSecond < 20 -> 1
        else -> 2
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("promo_video_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
        border = BorderStroke(2.dp, GoldBright),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(color = GoldBright, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = "30 SEC",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.Black,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.promo_video_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = GoldHighlight,
                    )
                }
                Text(
                    text = "0:${currentSecond.toString().padStart(2, '0')} / 0:30",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }

            // Animated 30-second video stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = when (slideIndex) {
                                0 -> listOf(Color(0xFF0A0A0A), Color(0xFF332400))
                                1 -> listOf(Color(0xFF082012), Color(0xFF0D0D0D))
                                else -> listOf(Color(0xFF2B1C00), Color(0xFF080808))
                            },
                        ),
                    )
                    .clickable { isPlaying = !isPlaying }
                    .testTag("promo_video_player_box"),
            ) {
                // Play/Pause indicator top-right
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = GoldBright,
                        modifier = Modifier.size(22.dp),
                    )
                }

                // Real app badge top-left
                Surface(
                    color = Color.Black.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    Text(
                        text = "REAL APP • NO AI",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF86EFAC),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                // Center animated slogans
                Crossfade(
                    targetState = slideIndex,
                    animationSpec = tween(420),
                    label = "promoSlide",
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 20.dp),
                ) { slide ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        when (slide) {
                            0 -> {
                                Text(
                                    text = stringResource(R.string.promo_slogan_1),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 24.sp,
                                    ),
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "Gaane • Natak • Comedy",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = GoldHighlight,
                                    textAlign = TextAlign.Center,
                                )
                            }

                            1 -> {
                                Text(
                                    text = stringResource(R.string.promo_slogan_2),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        lineHeight = 28.sp,
                                    ),
                                    color = Color(0xFF86EFAC),
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "70% Malik • 30% Viewer Coin",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = GoldHighlight,
                                    textAlign = TextAlign.Center,
                                )
                            }

                            else -> {
                                Text(
                                    text = stringResource(R.string.promo_slogan_3),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 25.sp,
                                    ),
                                    color = GoldBright,
                                    textAlign = TextAlign.Center,
                                )
                                Surface(
                                    color = Color(0xFF25D366),
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text(
                                        text = "Facebook • Instagram • YouTube Pe Daalo",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.Black,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom progress bar
                LinearProgressIndicator(
                    progress = { (currentSecond + 1) / 30f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .align(Alignment.BottomCenter),
                    color = GoldBright,
                    trackColor = Color.White.copy(alpha = 0.2f),
                )
            }

            // Explicit slogan checklist under player so all 3 lines are always readable
            Text(
                text = "Video Dekho Paisa Kamao! • Video Dekho, Ad Dekho, Roz Paisa Kamao! • Abhi Download Karo!",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color(0xFFE5E7EB),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            // Download progress bar while encoding real 30s MP4
            if (isDownloadingVideo) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    LinearProgressIndicator(
                        progress = { downloadProgress.coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = Color(0xFF25D366),
                        trackColor = Color(0xFF27272A),
                    )
                    Text(
                        text = "30s Video ban raha hai… ${(downloadProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF86EFAC),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Download Video + Share buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onDownloadVideo,
                    enabled = !isDownloadingVideo,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("promo_video_download_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldBright,
                        contentColor = Color.Black,
                    ),
                ) {
                    if (isDownloadingVideo) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.Black,
                            strokeWidth = 2.5.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = "  ${stringResource(R.string.promo_video_download_short)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                    )
                }

                if (savedVideoUri != null) {
                    Button(
                        onClick = { onShareSavedVideo(savedVideoUri) },
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("promo_video_share_saved_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF25D366),
                            contentColor = Color.Black,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share Video",
                            tint = Color.Black,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = " Share",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        )
                    }
                }
            }

            if (onOpenPromotionPage != null) {
                OutlinedButton(
                    onClick = onOpenPromotionPage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("home_open_promo_page_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, Color.White),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "  ${stringResource(R.string.promo_page_title)} (500 Coin Bonus)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
