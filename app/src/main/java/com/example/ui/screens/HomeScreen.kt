package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PromoMediaGenerator
import com.example.data.ShareAndInstallHelper
import com.example.data.SocialPlatform
import com.example.model.AdOwnerType
import com.example.model.RewardsUiState
import com.example.model.VideoCategory
import com.example.model.VideoItem
import com.example.ui.components.AdMobBannerAdBar
import com.example.ui.components.InlineFeedAdCard
import com.example.ui.components.PromoVideoCard
import com.example.ui.components.RevenueSplitBanner
import com.example.ui.components.YouTubeVideoCard
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    uiState: RewardsUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (VideoCategory) -> Unit,
    onClaimDailyBonus: () -> Unit,
    onWatchCompanyAd: () -> Unit,
    onReferFriendWhatsApp: () -> Unit,
    onShareAllApps: () -> Unit,
    onOpenInstallGuide: () -> Unit,
    onInstallAppDirect: () -> Unit = onOpenInstallGuide,
    onOpenCompanyAdPage: () -> Unit,
    onOpenBrandPartnerPage: () -> Unit = onOpenCompanyAdPage,
    onOpenAdFormWithType: (AdOwnerType) -> Unit = { onOpenCompanyAdPage() },
    onOpenSubmitVideoPage: () -> Unit = {},
    onPublishApp: () -> Unit = {},
    onSharePublishedApp: () -> Unit = onShareAllApps,
    onWatchVideo: (VideoItem) -> Unit,
    onToggleLikeVideo: (VideoItem) -> Unit,
    onToggleSubscribeChannel: (String) -> Unit,
    onShareVideo: (VideoItem) -> Unit,
    onShareVideoToPlatform: (VideoItem, SocialPlatform) -> Unit = { v, _ -> onShareVideo(v) },
    onOpenPromotionPage: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onSharedPromoReward: (String) -> Unit = {},
    onOpenComments: (VideoItem) -> Unit,
    onSeeAllVideos: () -> Unit,
    onOpenWallet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showAdChoiceDialog by remember { mutableStateOf(false) }
    var isDownloadingPromoVideo by remember { mutableStateOf(false) }
    var promoVideoProgress by remember { mutableFloatStateOf(0f) }
    var savedPromoVideoUri by remember { mutableStateOf<Uri?>(null) }

    if (showAdChoiceDialog) {
        AlertDialog(
            onDismissRequest = { showAdChoiceDialog = false },
            containerColor = Color(0xFF141414),
            title = {
                Text(
                    text = stringResource(R.string.ad_choice_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ad_owner_choice_dialog"),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = {
                            showAdChoiceDialog = false
                            onOpenAdFormWithType(AdOwnerType.SELF)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("ad_choice_self_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldBright,
                            contentColor = Color.Black,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.ad_choice_self),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                        )
                    }
                    Button(
                        onClick = {
                            showAdChoiceDialog = false
                            onOpenAdFormWithType(AdOwnerType.OTHER)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("ad_choice_other_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.ad_choice_other),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAdChoiceDialog = false }) {
                    Text(text = "Band Karo", color = GoldHighlight)
                }
            },
        )
    }
    val query = uiState.searchQuery.trim().lowercase()
    val filteredVideos = uiState.videos.filter { video ->
        val matchesCategory = uiState.selectedCategory == VideoCategory.ALL ||
            video.category == uiState.selectedCategory
        val matchesSearch = query.isEmpty() ||
            video.title.lowercase().contains(query) ||
            video.subtitle.lowercase().contains(query) ||
            video.artistOrHero.lowercase().contains(query) ||
            video.category.label.lowercase().contains(query)
        matchesCategory && matchesSearch
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .testTag("home_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 000. BIG TOP 70% MALIK / 30% CUSTOMER REVENUE SPLIT BANNER (Visible immediately!)
            item {
                RevenueSplitBanner(
                    compact = false,
                    modifier = Modifier.testTag("home_top_revenue_split_banner"),
                )
            }

            // 00. BIG TOP "APP INSTALL KARO" BUTTON -> 1-tap Home Screen icon ('Video Dekho Paisa Kamao')
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_top_install_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
                    border = BorderStroke(width = 2.dp, color = GoldBright),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF2B2000), Color(0xFF121212)),
                                ),
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.install_top_subtitle),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = onInstallAppDirect,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("home_top_install_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldBright,
                                contentColor = Color.Black,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "  ${stringResource(R.string.install_app_cta)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TextButton(
                            onClick = onOpenInstallGuide,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("home_install_guide_link"),
                        ) {
                            Text(
                                text = "3-Step Install Guide PDF / Photo →",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = GoldHighlight,
                            )
                        }
                    }
                }
            }

            // 0. TOP SHARE CARD — "App Ko Share Karo" (Publish AI Studio se hoga, App se nahi)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_share_top_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0D2818)),
                    border = BorderStroke(width = 2.dp, color = Color(0xFF25D366)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Surface(
                            color = Color(0xFF25D366),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = stringResource(R.string.real_badge_100_percent),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.Black,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }

                        Text(
                            text = stringResource(R.string.publish_app_subtitle),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )

                        Button(
                            onClick = onSharePublishedApp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("published_share_all_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF25D366),
                                contentColor = Color.Black,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "  ${stringResource(R.string.published_share_cta)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 0b. BIG YELLOW "APNI COMPANY KA AD LAGAO - ₹499 SE SHURU" BUTTON -> Click karte hi Form khule!
            item {
                Button(
                    onClick = onOpenCompanyAdPage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .testTag("home_apna_ad_dalo_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldBright,
                        contentColor = Color.Black,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(26.dp),
                    )
                    Text(
                        text = "  ${stringResource(R.string.home_company_yellow_cta)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // 0c. EXECUTIVE "BADE BRAND KE LIYE - APNA AD YAHA CHALAO" CARD
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenBrandPartnerPage)
                        .testTag("home_brand_partner_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
                    border = BorderStroke(2.dp, GoldBright),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF332600), Color(0xFF0E0E0E)),
                                ),
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GoldBright),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BusinessCenter,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = stringResource(R.string.brand_home_cta),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        lineHeight = 19.sp,
                                    ),
                                    color = GoldHighlight,
                                )
                                Text(
                                    text = stringResource(R.string.brand_home_sub),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                )
                            }
                        }
                        Button(
                            onClick = onOpenBrandPartnerPage,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("home_brand_partner_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black,
                            ),
                        ) {
                            Text(
                                text = "Brand Rate Card & Contact →",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            )
                        }
                    }
                }
            }

            // 0d. 30-SECOND APP KI PROMOTION VIDEO + APP KA PRACHAR KARO (500 Coin Bonus)
            item {
                PromoVideoCard(
                    isDownloadingVideo = isDownloadingPromoVideo,
                    downloadProgress = promoVideoProgress,
                    savedVideoUri = savedPromoVideoUri,
                    onDownloadVideo = {
                        if (!isDownloadingPromoVideo) {
                            isDownloadingPromoVideo = true
                            promoVideoProgress = 0.05f
                            scope.launch {
                                val result = PromoMediaGenerator.generateAndSavePromoVideoMp4(
                                    context = context,
                                    referralCode = uiState.referralCode,
                                    onProgress = { progress -> promoVideoProgress = progress },
                                )
                                isDownloadingPromoVideo = false
                                result.onSuccess { uri ->
                                    savedPromoVideoUri = uri
                                    onShowMessage("30s Promo Video Gallery me save ho gaya! Ab Facebook/Instagram/YouTube pe daalein.")
                                }.onFailure { err ->
                                    onShowMessage(err.message ?: "Video save karne me dikkat aayi.")
                                }
                            }
                        }
                    },
                    onShareSavedVideo = { uri ->
                        PromoMediaGenerator.shareSavedMedia(
                            context = context,
                            mediaUri = uri,
                            mimeType = "video/mp4",
                            referralCode = uiState.referralCode,
                            chooserTitle = "30s Promo Video Share Karo",
                        )
                        onSharedPromoReward("Promo Video")
                    },
                    onOpenPromotionPage = onOpenPromotionPage,
                )
            }

            // 1. REAL APP HAI, AI NAHI HAI + DIRECT MALIK WHATSAPP (8791502271)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_real_contact_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
                    border = BorderStroke(2.dp, GoldBright),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF2B2000), Color(0xFF111111)),
                                ),
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GoldBright),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.real_badge_title),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 20.sp,
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.testTag("home_real_badge_title"),
                                )
                                Text(
                                    text = stringResource(R.string.real_badge_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE5E7EB),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    ShareAndInstallHelper.openWhatsAppChat(
                                        context = context,
                                        phone10Digits = ShareAndInstallHelper.OWNER_CONTACT_NUMBER,
                                        message = "Namaste Malik, maine Video Dekho Paisa Kamao app se contact kiya hai.",
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("home_owner_whatsapp_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF25D366),
                                    contentColor = Color.Black,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Chat,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "  ${stringResource(R.string.real_owner_whatsapp_cta)}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Button(
                                onClick = { ShareAndInstallHelper.dialOwnerNumber(context) },
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("home_owner_call_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color.Black,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = "Call Malik",
                                    tint = Color.Black,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 2. REAL STATS ONLY (Video Views, Ad Views, Real Earned Coins)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenWallet)
                        .testTag("home_real_stats_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
                    border = BorderStroke(1.dp, Color(0xFF3F3F46)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            RealStatMiniBox(
                                label = stringResource(R.string.real_stats_video_views),
                                value = uiState.totalAppVideoViews.toString(),
                                icon = Icons.Rounded.Visibility,
                                modifier = Modifier.weight(1f),
                            )
                            RealStatMiniBox(
                                label = stringResource(R.string.real_stats_ad_views),
                                value = uiState.totalAppAdViews.toString(),
                                icon = Icons.Rounded.Tv,
                                modifier = Modifier.weight(1f),
                            )
                            RealStatMiniBox(
                                label = "Real Coins",
                                value = "${uiState.userCoins}c",
                                icon = Icons.Rounded.MonetizationOn,
                                highlight = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Text(
                            text = stringResource(R.string.real_coin_rule_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldHighlight,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // 2b. YouTube-style 70% Malik / 30% Customer Paisa Batwara summary (already highlighted at top too)

            // 3. Verified Real Phone Status Card (No false VPN/Fake Phone blocks)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_real_phone_status_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0D2818)),
                    border = BorderStroke(1.5.dp, Color(0xFF25D366)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = Color(0xFF86EFAC),
                            modifier = Modifier.size(26.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.fraud_vpn_banner_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                            )
                            Text(
                                text = stringResource(R.string.real_phone_status_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFDCFCE7),
                            )
                        }
                        Surface(color = Color(0xFF25D366), shape = RoundedCornerShape(50)) {
                            Text(
                                text = stringResource(R.string.fraud_no_coin_badge),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // 4. 1-Hour Speed-Limit Cooldown Card
            if (uiState.isInVideoCooldown) {
                item {
                    val mins = uiState.cooldownRemainingSec / 60
                    val secs = uiState.cooldownRemainingSec % 60
                    val formattedTime = "%02d:%02d".format(mins, secs)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_cooldown_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF2B2100)),
                        border = BorderStroke(2.dp, GoldBright),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GoldBright),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HourglassTop,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = stringResource(R.string.cooldown_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                )
                                Text(
                                    text = stringResource(R.string.cooldown_remaining, formattedTime),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = GoldHighlight,
                                )
                            }
                        }
                    }
                }
            }

            // 5. APNI VIDEO BHEJO (Real WhatsApp video submission!)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_send_own_video_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
                    border = BorderStroke(1.5.dp, Color(0xFF25D366)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.send_own_video_subtitle),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                        )
                        Button(
                            onClick = onOpenSubmitVideoPage,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("home_send_own_video_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideoCall,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "  ${stringResource(R.string.send_own_video_cta)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            )
                        }
                    }
                }
            }

            // 6. REAL COMPANY AD SLOT (shows real company ad OR honest "Yaha Aapki Company ka Ad Aa Sakta Hai - Contact Karo")
            item {
                val activeAd = uiState.activeCompanyAd
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (activeAd != null) onWatchCompanyAd() else onOpenCompanyAdPage()
                        }
                        .testTag("home_company_ad_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1400)),
                    border = BorderStroke(2.dp, GoldBright),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF2B2000), Color(0xFF121212)),
                                ),
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GoldBright),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = activeAd?.companyName ?: stringResource(R.string.empty_ad_slot_title),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        lineHeight = 19.sp,
                                    ),
                                    color = GoldHighlight,
                                )
                                Text(
                                    text = activeAd?.tagline ?: stringResource(R.string.home_company_banner_sub),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                )
                            }
                        }

                        if (activeAd != null) {
                            Button(
                                onClick = onWatchCompanyAd,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("home_watch_real_ad_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldBright,
                                    contentColor = Color.Black,
                                ),
                            ) {
                                Text(
                                    text = "Asli Ad Dekho (+${activeAd.rewardCoinsPerView} Coins)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                )
                            }
                        }

                        Text(
                            text = "${stringResource(R.string.ad_30_percent_notice)}\n${stringResource(R.string.ad_upi_axl_instruction)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF86EFAC),
                        )

                        Button(
                            onClick = { showAdChoiceDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("home_company_ad_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "  ${stringResource(R.string.apna_ad_dalo_cta)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 7. REFERRAL, SHARE & INSTALL CARD
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_referral_install_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
                    border = BorderStroke(1.5.dp, Color(0xFF3F3F46)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onReferFriendWhatsApp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("home_refer_whatsapp_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldBright,
                                contentColor = Color.Black,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "  ${stringResource(R.string.refer_friend_cta)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onInstallAppDirect,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_install_app_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color.Black,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = " ${stringResource(R.string.install_app_cta)}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    maxLines = 1,
                                )
                            }

                            OutlinedButton(
                                onClick = onShareAllApps,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_share_all_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.5.dp, Color.White),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = " Share App",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                )
                            }
                        }

                        Text(
                            text = "Code: ${uiState.referralCode} • Shares: ${uiState.shareCount} • Ref: ${uiState.referralsCompletedCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD1D5DB),
                        )
                    }
                }
            }

            // 8. Search + Categories + Real Videos Section
            item {
                YoutubeStyleSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = onSearchQueryChange,
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VideoCategory.entries) { category ->
                        val selected = category == uiState.selectedCategory
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectCategory(category) },
                            label = {
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                )
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_chip_${category.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color.White,
                                selectedLabelColor = Color.Black,
                                containerColor = Color(0xFF1A1A1A),
                                labelColor = Color.White,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = Color(0xFF3F3F46),
                                selectedBorderColor = Color.Transparent,
                            ),
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.videos_header),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    TextButton(
                        onClick = onSeeAllVideos,
                        modifier = Modifier.testTag("home_see_all_videos_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.home_see_all),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = GoldHighlight,
                        )
                    }
                }
            }

            if (filteredVideos.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
                        border = BorderStroke(1.dp, Color(0xFF3F3F46)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.empty_videos_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.empty_videos_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD1D5DB),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                filteredVideos.forEachIndexed { index, video ->
                    item(key = "home_vid_${video.id}") {
                        YouTubeVideoCard(
                            video = video,
                            isLiked = uiState.likedVideoIds.contains(video.id),
                            isSubscribed = uiState.subscribedChannels.contains(video.artistOrHero),
                            onPlayClick = { onWatchVideo(video) },
                            onLikeClick = { onToggleLikeVideo(video) },
                            onShareClick = { onShareVideo(video) },
                            onShareToPlatform = { platform -> onShareVideoToPlatform(video, platform) },
                            onSubscribeClick = { onToggleSubscribeChannel(video.artistOrHero) },
                            onCommentClick = { onOpenComments(video) },
                            bannerAdUnitId = uiState.admobBannerId,
                            onBannerAdClick = onWatchCompanyAd,
                        )
                    }
                        // Har 3 Video ke baad 1 Ad Video aaye!
                        if ((index + 1) % 3 == 0) {
                            item(key = "home_inline_ad_$index") {
                                InlineFeedAdCard(
                                    activeAd = uiState.activeCompanyAd,
                                    interstitialAdId = uiState.admobInterstitialId,
                                    onWatchAd = onWatchCompanyAd,
                                    onContactForAd = onOpenCompanyAdPage,
                                )
                            }
                        }
                }

                item(key = "home_bottom_admob_banner") {
                    AdMobBannerAdBar(
                        bannerAdUnitId = uiState.admobBannerId,
                        onBannerClick = onWatchCompanyAd,
                    )
                }

                if (filteredVideos.any { it.isSample }) {
                    item(key = "home_sample_video_notice") {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_sample_video_notice_card"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1F1600)),
                            border = BorderStroke(1.5.dp, GoldBright),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.sample_videos_footer_note),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = GoldHighlight,
                                    textAlign = TextAlign.Center,
                                )
                                Button(
                                    onClick = onOpenSubmitVideoPage,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF25D366),
                                        contentColor = Color.Black,
                                    ),
                                ) {
                                    Text(
                                        text = stringResource(R.string.send_own_video_cta),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Honest footer
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = GoldHighlight,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.home_demo_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RealStatMiniBox(
    label: String,
    value: String,
    icon: ImageVector,
    highlight: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (highlight) Color(0xFF2B2000) else Color(0xFF1E1E1E))
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlight) GoldHighlight else Color.White,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = if (highlight) GoldHighlight else Color.White,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFD1D5DB),
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
fun VideoRewardCard(
    video: VideoItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("video_card_${video.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (video.isWatched) EmeraldBright.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(112.dp)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black),
            ) {
                val thumb = video.thumbnailRes
                if (thumb != null) {
                    Image(
                        painter = painterResource(id = thumb),
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(GoldBright),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_video),
                        tint = Color.Black,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(color = Color(0xFF262626), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = video.category.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    if (video.isWatched) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = stringResource(R.string.videos_watched),
                            tint = EmeraldBright,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = video.artistOrHero,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD1D5DB),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(color = Color(0xFF262626), shape = RoundedCornerShape(50)) {
                            Text(
                                text = "${video.viewCount} Views",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = GoldHighlight,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            text = if (video.isWatched) stringResource(R.string.videos_watched) else stringResource(R.string.videos_watch_now),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                    }
                    Text(
                        text = "Is Video ki kamai ka 30% tumko milega (+${video.rewardCoins} Coin)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF86EFAC),
                        maxLines = 2,
                    )
                }
            }
        }
    }
