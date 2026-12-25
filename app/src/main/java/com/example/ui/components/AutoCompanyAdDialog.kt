package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ShareAndInstallHelper
import com.example.model.RealCompanyAd
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import kotlinx.coroutines.delay

/**
 * Full-screen Company Ad display shown ONLY when a real Company Ad published by Malik is active.
 * Google AdMob Interstitial & Rewarded ads are handled by the real Google Mobile Ads SDK via AdMobManager.
 */
@Composable
fun AutoCompanyAdScreen(
    activeAd: RealCompanyAd?,
    onAdFinishedAutoPlayVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (activeAd == null) {
        LaunchedEffect(Unit) {
            onAdFinishedAutoPlayVideo()
        }
        return
    }

    val context = LocalContext.current
    val totalSeconds = activeAd.durationSec.coerceIn(5, 60)
    val skipUnlockElapsed = 5
    var secondsLeft by remember(activeAd.id) { mutableIntStateOf(totalSeconds) }
    val elapsed = (totalSeconds - secondsLeft).coerceAtLeast(0)
    val canSkip = elapsed >= skipUnlockElapsed
    val skipCountdown = (skipUnlockElapsed - elapsed).coerceAtLeast(0)
    val progress = (elapsed.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)

    LaunchedEffect(activeAd.id) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
        onAdFinishedAutoPlayVideo()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("auto_company_ad_screen"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: AD badge + Timer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = GoldBright,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = "COMPANY AD • ${totalSeconds}s",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.Black,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }

                Surface(
                    color = Color(0xFF1A1A1A),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, GoldHighlight.copy(alpha = 0.7f)),
                ) {
                    Text(
                        text = "${secondsLeft}s",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = GoldHighlight,
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("company_ad_countdown"),
                    )
                }
            }

            // Center content: Real Company Ad
            run {
                Column(
                    modifier = Modifier.widthIn(max = 440.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier.size(132.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.18f),
                                style = Stroke(width = 8.dp.toPx()),
                            )
                            drawArc(
                                brush = Brush.sweepGradient(listOf(GoldBright, GoldHighlight, GoldBright)),
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(GoldBright),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(46.dp),
                            )
                        }
                    }

                    Text(
                        text = activeAd.companyName,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 26.sp,
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = activeAd.tagline,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFFE5E7EB),
                        textAlign = TextAlign.Center,
                    )

                    if (activeAd.contactOrUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                val target = activeAd.contactOrUrl.trim()
                                val digits = target.filter { it.isDigit() }
                                if (digits.length >= 10 && !target.contains(".")) {
                                    ShareAndInstallHelper.openWhatsAppChat(
                                        context,
                                        digits.takeLast(10),
                                        "Hello ${activeAd.companyName}, maine aapka ad dekha.",
                                    )
                                } else {
                                    ShareAndInstallHelper.openExternalLink(context, target)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, Color.White),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "  Sampark: ${activeAd.contactOrUrl}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }

                    Surface(
                        color = Color(0xFF1F1F1F),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, GoldBright),
                    ) {
                        Text(
                            text = "Real Reward: +${activeAd.rewardCoinsPerView} Coins",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = GoldHighlight,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.ad_30_percent_notice),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF86EFAC),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // Bottom YouTube-style progress bar + Skip button (unlocks strictly after 5 seconds!)
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.company_ad_seconds_left, secondsLeft),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = onAdFinishedAutoPlayVideo,
                        enabled = canSkip,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black,
                            disabledContainerColor = Color(0xFF262626),
                            disabledContentColor = Color(0xFF9CA3AF),
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("company_ad_skip_button"),
                    ) {
                        Text(
                            text = if (canSkip) {
                                stringResource(R.string.ad_skip_now)
                            } else {
                                stringResource(R.string.ad_skip_wait, skipCountdown)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        )
                        if (canSkip) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = GoldBright,
                    trackColor = Color.White.copy(alpha = 0.25f),
                )
            }
        }
    }
}
