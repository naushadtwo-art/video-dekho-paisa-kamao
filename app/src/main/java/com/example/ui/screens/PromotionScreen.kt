package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PromoMediaGenerator
import com.example.data.ShareAndInstallHelper
import com.example.data.SocialPlatform
import com.example.ui.components.MalikContactBar
import com.example.ui.components.PromoVideoCard
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import kotlinx.coroutines.launch

/**
 * Full-screen "APP KA PRACHAR KARO" Promotion Hub:
 * - Copy App Link
 * - Download App Promo Photo (1080x1920 PNG)
 * - Download App Promo Video (30s MP4)
 * - 4 direct social launch buttons (WhatsApp, Facebook, Instagram, YouTube)
 * - Clear 500 Coin Bonus rule for top referrers
 */
@Composable
fun PromotionScreen(
    referralCode: String,
    shareCount: Int,
    referralsCompletedCount: Int,
    onBack: () -> Unit,
    onSharedReward: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val appLink = remember(referralCode) { ShareAndInstallHelper.buildReferralLink(referralCode) }

    var isDownloadingPhoto by remember { mutableStateOf(false) }
    var savedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    var isDownloadingVideo by remember { mutableStateOf(false) }
    var videoProgress by remember { mutableFloatStateOf(0f) }
    var savedVideoUri by remember { mutableStateOf<Uri?>(null) }

    val triggerDownloadVideo: () -> Unit = {
        if (!isDownloadingVideo) {
            isDownloadingVideo = true
            videoProgress = 0.05f
            scope.launch {
                val res = PromoMediaGenerator.generateAndSavePromoVideoMp4(
                    context = context,
                    referralCode = referralCode,
                    onProgress = { progress -> videoProgress = progress },
                )
                isDownloadingVideo = false
                res.onSuccess { uri ->
                    savedVideoUri = uri
                    onShowMessage("30s Promo Video Gallery me save ho gaya! Ab Facebook/Instagram/YouTube pe daalein.")
                }.onFailure { err ->
                    onShowMessage(err.message ?: "Video save karne me dikkat aayi. Photo download try karein.")
                }
            }
        }
    }

    val triggerDownloadPhoto: () -> Unit = {
        if (!isDownloadingPhoto) {
            isDownloadingPhoto = true
            scope.launch {
                val res = PromoMediaGenerator.savePromoPhotoToGallery(
                    context = context,
                    referralCode = referralCode,
                )
                isDownloadingPhoto = false
                res.onSuccess { uri ->
                    savedPhotoUri = uri
                    onShowMessage("App Promo Photo Gallery me save ho gaya! Ab Share karke logo ko jodein.")
                }.onFailure { err ->
                    onShowMessage(err.message ?: "Photo save karne me dikkat aayi.")
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("promotion_screen"),
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0E0E0E))
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("promo_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = Color.White,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.promo_page_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = GoldHighlight,
                )
                Text(
                    text = "Facebook, Instagram, YouTube pe daalo, logo ko jodo",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD1D5DB),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // 1. 500 Coin Bonus Banner
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("promo_bonus_banner"),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF231900)),
                        border = BorderStroke(2.dp, GoldBright),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xFF3A2900), Color(0xFF141414)),
                                    ),
                                )
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Surface(color = GoldBright, shape = RoundedCornerShape(50)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MonetizationOn,
                                        contentDescription = null,
                                        tint = Color.Black,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "TOP PROMOTER BONUS",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.Black,
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.promo_bonus_500),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.promo_social_hint),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFF86EFAC),
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Aapke Shares: $shareCount • Judne wale Dost: $referralsCompletedCount",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = GoldHighlight,
                            )
                        }
                    }
                }

                // 2. Three Core Promotion Actions
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
                        border = BorderStroke(1.5.dp, Color(0xFF3F3F46)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Prachar Ka Samaan (1 Click Me)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                            )

                            // Link preview box
                            Surface(
                                color = Color(0xFF0A0A0A),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF27272A)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = appLink,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GoldHighlight,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }

                            // Action 1: App ka Link Copy Karo
                            Button(
                                onClick = {
                                    PromoMediaGenerator.copyAppLinkToClipboard(context, referralCode)
                                    onShowMessage("App ka Link copy ho gaya! Ab WhatsApp, Facebook, Instagram, YouTube pe paste karein.")
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("promo_copy_link_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color.Black,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "  ${stringResource(R.string.promo_copy_link_cta)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                )
                            }

                            // Action 2: App ki Photo Download Karo
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = triggerDownloadPhoto,
                                    enabled = !isDownloadingPhoto,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .testTag("promo_download_photo_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GoldBright,
                                        contentColor = Color.Black,
                                    ),
                                ) {
                                    if (isDownloadingPhoto) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = Color.Black,
                                            strokeWidth = 2.5.dp,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Image,
                                            contentDescription = null,
                                            tint = Color.Black,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Text(
                                        text = "  ${stringResource(R.string.promo_download_photo_cta)}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (savedPhotoUri != null) {
                                    Button(
                                        onClick = {
                                            PromoMediaGenerator.shareSavedMedia(
                                                context = context,
                                                mediaUri = savedPhotoUri!!,
                                                mimeType = "image/png",
                                                referralCode = referralCode,
                                                chooserTitle = "Promo Photo Share Karo",
                                            )
                                            onSharedReward("Promo Photo")
                                        },
                                        modifier = Modifier
                                            .height(54.dp)
                                            .testTag("promo_share_saved_photo_button"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF25D366),
                                            contentColor = Color.Black,
                                        ),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = "Share Photo",
                                            tint = Color.Black,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }

                            // Action 3: App ki Video Download Karo
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = triggerDownloadVideo,
                                    enabled = !isDownloadingVideo,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .testTag("promo_download_video_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF25D366),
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
                                            imageVector = Icons.Rounded.VideoFile,
                                            contentDescription = null,
                                            tint = Color.Black,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Text(
                                        text = if (isDownloadingVideo) {
                                            "  Video ban raha hai ${(videoProgress * 100).toInt()}%"
                                        } else {
                                            "  ${stringResource(R.string.promo_download_video_cta)}"
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (savedVideoUri != null) {
                                    Button(
                                        onClick = {
                                            PromoMediaGenerator.shareSavedMedia(
                                                context = context,
                                                mediaUri = savedVideoUri!!,
                                                mimeType = "video/mp4",
                                                referralCode = referralCode,
                                                chooserTitle = "30s Promo Video Share Karo",
                                            )
                                            onSharedReward("Promo Video")
                                        },
                                        modifier = Modifier
                                            .height(54.dp)
                                            .testTag("promo_share_saved_video_button"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = GoldBright,
                                            contentColor = Color.Black,
                                        ),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = "Share Video",
                                            tint = Color.Black,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }

                            if (savedPhotoUri != null || savedVideoUri != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF86EFAC),
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Download ho gaya! Phone Gallery me saved hai.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF86EFAC),
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Embedded 30-second Promotion Video preview
                item {
                    PromoVideoCard(
                        isDownloadingVideo = isDownloadingVideo,
                        downloadProgress = videoProgress,
                        savedVideoUri = savedVideoUri,
                        onDownloadVideo = triggerDownloadVideo,
                        onShareSavedVideo = { uri ->
                            PromoMediaGenerator.shareSavedMedia(
                                context = context,
                                mediaUri = uri,
                                mimeType = "video/mp4",
                                referralCode = referralCode,
                                chooserTitle = "30s Promo Video Share Karo",
                            )
                            onSharedReward("Promo Video")
                        },
                    )
                }

                // 4. Direct Social Platform Launch Buttons
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
                        border = BorderStroke(1.5.dp, Color(0xFF3F3F46)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = "Direct App Pe Daalo (1 Click)",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SocialLaunchButton(
                                    platform = SocialPlatform.WHATSAPP,
                                    onClick = {
                                        val ok = PromoMediaGenerator.shareAppToPlatform(
                                            context, SocialPlatform.WHATSAPP, referralCode,
                                        )
                                        if (ok) onSharedReward("WhatsApp")
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                SocialLaunchButton(
                                    platform = SocialPlatform.FACEBOOK,
                                    onClick = {
                                        val ok = PromoMediaGenerator.shareAppToPlatform(
                                            context, SocialPlatform.FACEBOOK, referralCode,
                                        )
                                        if (ok) onSharedReward("Facebook")
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SocialLaunchButton(
                                    platform = SocialPlatform.INSTAGRAM,
                                    onClick = {
                                        val ok = PromoMediaGenerator.shareAppToPlatform(
                                            context, SocialPlatform.INSTAGRAM, referralCode,
                                        )
                                        if (ok) {
                                            onSharedReward("Instagram")
                                            onShowMessage("Link & message copy ho gaya! Instagram pe paste karein.")
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                SocialLaunchButton(
                                    platform = SocialPlatform.YOUTUBE,
                                    onClick = {
                                        val ok = PromoMediaGenerator.shareAppToPlatform(
                                            context, SocialPlatform.YOUTUBE, referralCode,
                                        )
                                        if (ok) {
                                            onSharedReward("YouTube")
                                            onShowMessage("Link & message copy ho gaya! YouTube description me paste karein.")
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        MalikContactBar()
    }
}

@Composable
private fun SocialLaunchButton(
    platform: SocialPlatform,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .height(50.dp)
            .testTag("promo_social_${platform.name.lowercase()}_button"),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(platform.brandColorHex),
            contentColor = Color(platform.contentOnBrand),
        ),
    ) {
        Icon(
            imageVector = Icons.Rounded.Share,
            contentDescription = null,
            tint = Color(platform.contentOnBrand),
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = " ${platform.buttonLabel}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
