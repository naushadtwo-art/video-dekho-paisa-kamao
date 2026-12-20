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
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
 * YouTube-style 30-second Company Ad gate shown right after app launch (and before video playback).
 * - Shows a Skip button that unlocks strictly AFTER 5 seconds.
 * - Shows ONLY a real Company Ad published by Malik; if no company has placed an ad yet,
 *   honestly displays "Yaha Aapki Company ka Ad Aa Sakta Hai - Contact Karo" with zero fake ads.
 * - Clearly shows the 70% Malik / 30% Viewer revenue split.
 */
@Composable
fun AutoCompanyAdScreen(
    activeAd: RealCompanyAd?,
    interstitialAdId: String = AdMobConfig.DEFAULT_INTERSTITIAL_AD_ID,
    onContactForAd: () -> Unit,
    onAdFinishedAutoPlayVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val totalSeconds = (activeAd?.durationSec ?: 30).coerceIn(5, 60)
    val skipUnlockElapsed = 5
    var secondsLeft by remember(activeAd?.id ?: "empty_slot") { mutableIntStateOf(totalSeconds) }
    val elapsed = (totalSeconds - secondsLeft).coerceAtLeast(0)
    val canSkip = elapsed >= skipUnlockElapsed
    val skipCountdown = (skipUnlockElapsed - elapsed).coerceAtLeast(0)
    val progress = (elapsed.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)

    LaunchedEffect(activeAd?.id ?: "empty_slot") {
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
            .testTag(if (activeAd != null) "auto_company_ad_screen" else "empty_company_ad_screen"),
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
                        text = if (activeAd != null) "COMPANY AD • 30s" else "AD - Sponsored by Google • 30s",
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

            // Center content: Real Company Ad OR Google AdMob 30s Interstitial Ad Slot
            if (activeAd == null) {
                Card(
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0D141F)),
                    border = BorderStroke(2.dp, Color(0xFF3B82F6)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BrandLogoBadge(size = 64.dp, borderWidth = 2.5.dp)

                        Surface(
                            color = Color(0xFF1E3A8A),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color(0xFF60A5FA)),
                        ) {
                            Text(
                                text = stringResource(R.string.ad_sponsored_by_google),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }

                        Surface(
                            color = Color(0xFF0A0A0A),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFF3B82F6).copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = "Interstitial Ad ID: ${interstitialAdId.ifBlank { AdMobConfig.DEFAULT_INTERSTITIAL_AD_ID }}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF93C5FD),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }

                        Surface(
                            color = Color(0xFF25D366),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = "1 Ad = +30 Coin (30% Hissa)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.ad_30_percent_notice),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF86EFAC),
                            textAlign = TextAlign.Center,
                        )

                        Text(
                            text = stringResource(R.string.empty_ad_slot_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 24.sp,
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("empty_ad_slot_title"),
                        )

                        Text(
                            text = "Apni Dukaan ya Company ka Ad lagane ke liye neeche click karein",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE5E7EB),
                            textAlign = TextAlign.Center,
                        )

                        Surface(
                            color = Color(0xFF1F1F1F),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFF3F3F46)),
                        ) {
                            Text(
                                text = "1 Din - ₹499 • 7 Din - ₹1999 • 30 Din - ₹4999\nWhatsApp: ${ShareAndInstallHelper.OWNER_CONTACT_NUMBER}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = GoldHighlight,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }

                        RevenueSplitBanner(
                            compact = true,
                            modifier = Modifier.testTag("empty_ad_split_banner"),
                        )

                        Button(
                            onClick = onContactForAd,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("empty_ad_contact_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldBright,
                                contentColor = Color.Black,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "  ${stringResource(R.string.empty_ad_contact_cta)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                ShareAndInstallHelper.openWhatsAppChat(
                                    context = context,
                                    phone10Digits = ShareAndInstallHelper.OWNER_CONTACT_NUMBER,
                                    message = "Namaste Malik, mujhe apni Company ka Ad Video Dekho Paisa Kamao App me lagwana hai.",
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("empty_ad_whatsapp_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, Color(0xFF25D366)),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Chat,
                                contentDescription = null,
                                tint = Color(0xFF4ADE80),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "  ${stringResource(R.string.real_owner_whatsapp_cta)}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }
                }
            } else {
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

                    RevenueSplitBanner(
                        compact = true,
                        modifier = Modifier.testTag("company_ad_revenue_split_banner"),
                    )

                    Surface(
                        color = Color(0xFF1F1F1F),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, GoldBright),
                    ) {
                        Text(
                            text = "Real Reward: +${activeAd.rewardCoinsPerView} Coins (30% Hissa)",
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
