package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.PromoMediaGenerator
import com.example.data.SocialPlatform
import com.example.model.AdOwnerType
import com.example.model.HomeFeedCategory
import com.example.model.RewardsUiState
import com.example.model.VideoCategory
import com.example.model.VideoItem
import com.example.model.YouTubeSearchUiState
import com.example.model.YouTubeVideoResult
import com.example.ui.components.AdMobBannerAdBar
import com.example.ui.components.BrandAdsContactFormDialog
import com.example.ui.components.InlineFeedAdCard
import com.example.ui.components.ShortsAdsTwoColumnSection
import com.example.ui.components.YouTubeHomeSearchBar
import com.example.ui.components.YouTubeSearchLoadingCard
import com.example.ui.components.YouTubeSearchMessageCard
import com.example.ui.components.YouTubeSearchResultCard
import com.example.ui.components.YouTubeVideoCard
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

@Composable
fun HomeScreen(
    uiState: RewardsUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (VideoCategory) -> Unit = {},
    onWatchCompanyAd: () -> Unit,
    onWatchRewardedAd: () -> Unit = onWatchCompanyAd,
    onReferFriendWhatsApp: () -> Unit = {},
    onShareAllApps: () -> Unit = {},
    onOpenInstallGuide: () -> Unit = {},
    onInstallAppDirect: () -> Unit = onOpenInstallGuide,
    onOpenCompanyAdPage: () -> Unit = {},
    onOpenBrandPartnerPage: () -> Unit = onOpenCompanyAdPage,
    onOpenAdFormWithType: (AdOwnerType) -> Unit = { onOpenCompanyAdPage() },
    onOpenSubmitVideoPage: () -> Unit = {},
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
    onSeeAllVideos: () -> Unit = {},
    onOpenWallet: () -> Unit = {},
    onYouTubeSearchQueryChange: (String) -> Unit = {},
    onYouTubeSearchSubmit: () -> Unit = {},
    onYouTubeSearchClear: () -> Unit = {},
    onOpenYouTubeVideo: (YouTubeVideoResult) -> Unit = {},
    onLoadMoreVideos: () -> Unit = {},
    onSelectHomeCategory: (HomeFeedCategory) -> Unit = {},
    onRetryFeed: () -> Unit = {},
    onRetryLoadMoreFeed: () -> Unit = {},
    onSubmitAdForReview: (
        name: String,
        mobile: String,
        company: String,
        adType: String,
        message: String,
        mediaSummary: String,
    ) -> Unit = { _, _, _, _, _, _ -> },
    onSubmitAdPaymentUtr: (
        submissionId: String,
        companyName: String,
        planLabel: String,
        utrNumber: String,
    ) -> Unit = { _, _, _, _ -> },
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showSharePlatformDialog by remember { mutableStateOf(false) }
    var showBrandContactDialog by remember { mutableStateOf(false) }

    val activeSearchText = uiState.youtubeSearchQuery.ifBlank { uiState.searchQuery }
    val cleanQuery = activeSearchText.trim().lowercase()

    val filteredOwnerVideos = remember(uiState.videos, cleanQuery) {
        uiState.videos.filter { video ->
            cleanQuery.isEmpty() ||
                video.title.lowercase().contains(cleanQuery) ||
                video.subtitle.lowercase().contains(cleanQuery) ||
                video.artistOrHero.lowercase().contains(cleanQuery) ||
                video.category.label.lowercase().contains(cleanQuery)
        }
    }

    val filteredFeedVideos = remember(uiState.youtubeFeedVideos, cleanQuery) {
        uiState.youtubeFeedVideos.filter { video ->
            cleanQuery.isEmpty() ||
                video.title.lowercase().contains(cleanQuery) ||
                video.channelTitle.lowercase().contains(cleanQuery)
        }
    }

    // Infinite scroll trigger: load next 20 videos via nextPageToken when near the bottom
    LaunchedEffect(
        listState,
        cleanQuery,
        uiState.youtubeSearchState,
        uiState.isLoadingMoreFeed,
        uiState.isInitialFeedLoading,
    ) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisible >= totalItems - 3
        }
            .distinctUntilChanged()
            .filter {
                it &&
                    !uiState.isLoadingMoreFeed &&
                    !uiState.isInitialFeedLoading &&
                    (cleanQuery.isEmpty() || uiState.youtubeSearchState is YouTubeSearchUiState.Success)
            }
            .collect {
                onLoadMoreVideos()
            }
    }

    if (showSharePlatformDialog) {
        AppSharePlatformsDialog(
            onSelectPlatform = { platform ->
                showSharePlatformDialog = false
                val ok = PromoMediaGenerator.shareAppToPlatform(
                    context = context,
                    platform = platform,
                    referralCode = uiState.referralCode,
                )
                if (ok) {
                    onSharedPromoReward(platform.label)
                } else {
                    onShowMessage("${platform.label} open nahi hua — dobara koshish karein.")
                }
            },
            onShareAll = {
                showSharePlatformDialog = false
                onShareAllApps()
            },
            onDismiss = { showSharePlatformDialog = false },
        )
    }

    if (showBrandContactDialog) {
        BrandAdsContactFormDialog(
            myAdSubmissions = uiState.myAdSubmissions,
            onSubmitForReview = onSubmitAdForReview,
            onSubmitPaymentUtr = onSubmitAdPaymentUtr,
            onDismiss = { showBrandContactDialog = false },
            onSubmitted = onShowMessage,
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .testTag("home_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 0. Clear APK Version Banner (har nayi build me Build number +1 badhta hai)
            item(key = "home_version_banner") {
                Surface(
                    color = Color(0xFF1A1606),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, GoldBright),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_version_badge"),
                ) {
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                        ),
                        color = GoldHighlight,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }

            // 1. Unified YouTube-style Search Bar (Searches both Ads & Videos)
            item(key = "home_search_bar") {
                YouTubeHomeSearchBar(
                    query = activeSearchText,
                    isLoading = uiState.youtubeSearchState is YouTubeSearchUiState.Loading,
                    onQueryChange = { newText ->
                        onSearchQueryChange(newText)
                        onYouTubeSearchQueryChange(newText)
                    },
                    onSearchSubmit = onYouTubeSearchSubmit,
                    onClear = {
                        onSearchQueryChange("")
                        onYouTubeSearchClear()
                    },
                )
            }

            // 1b. Category Chips: All, Comedy, Music, News, Cricket, Movies
            item(key = "home_category_chips") {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_category_chips_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(
                        items = HomeFeedCategory.entries,
                        key = { it.name },
                    ) { category ->
                        val selected = uiState.selectedHomeFeedCategory == category &&
                            uiState.youtubeSearchState !is YouTubeSearchUiState.Success
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectHomeCategory(category) }
                                .testTag("home_category_chip_${category.name.lowercase()}"),
                            color = if (selected) GoldBright else Color(0xFF141414),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) GoldBright else Color(0xFF3F3F46),
                            ),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    ),
                                    color = if (selected) Color.Black else Color.White,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // 2. Small App Share button ("App Share Karo, Coin Kamao") -> WhatsApp, Facebook, Instagram, YouTube
            item(key = "home_small_share_row") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showSharePlatformDialog = true }
                        .testTag("home_share_app_small_button"),
                    color = Color(0xFF141414),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.75f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(18.dp),
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.share_all_cta),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(R.string.referral_rules_note),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF86EFAC),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Surface(
                            color = GoldBright,
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = "Share",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // 2b. Contact us for brand ads and trailers box
            item(key = "home_brand_ads_trailers_box") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showBrandContactDialog = true }
                        .testTag("home_brand_ads_trailers_contact_box"),
                    color = Color(0xFF141414),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.75f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(20.dp),
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.home_brand_ads_trailers_title),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(R.string.home_brand_ads_trailers_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFD1D5DB),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.size(8.dp))
                        Surface(
                            color = Color(0xFF25D366),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = stringResource(R.string.home_brand_ads_trailers_cta),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // 3. Shorts-Style 2-Column Company & Brand Ads (badged "Ad")
            item(key = "home_shorts_ads_grid") {
                ShortsAdsTwoColumnSection(
                    companyAds = uiState.companyAds,
                    searchQuery = activeSearchText,
                    onWatchCompanyAd = { onWatchCompanyAd() },
                    onWatchRewardedAd = onWatchRewardedAd,
                )
            }

            // 3b. Initial Feed Loading Spinner or Error Card with "Dobara koshish karo"
            if (uiState.isInitialFeedLoading && uiState.youtubeSearchState !is YouTubeSearchUiState.Loading) {
                item(key = "home_initial_feed_loading") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_feed_loading_card"),
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF141414),
                        border = BorderStroke(1.dp, Color(0xFF2E2E32)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = GoldBright,
                                strokeWidth = 2.5.dp,
                            )
                            Spacer(modifier = Modifier.size(12.dp))
                            Text(
                                text = "Videos load ho rahe hain…",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                            )
                        }
                    }
                }
            } else if (!uiState.feedErrorMessage.isNullOrBlank() && uiState.youtubeSearchState !is YouTubeSearchUiState.Error) {
                item(key = "home_initial_feed_error") {
                    YouTubeSearchMessageCard(
                        message = uiState.feedErrorMessage,
                        isError = true,
                        canRetry = true,
                        onRetry = onRetryFeed,
                        modifier = Modifier.testTag("home_feed_error_card"),
                    )
                }
            }

            // 4. Live Search Results (when user actively searched YouTube)
            when (val ytState = uiState.youtubeSearchState) {
                is YouTubeSearchUiState.Idle -> Unit
                is YouTubeSearchUiState.Loading -> {
                    item(key = "yt_search_loading") {
                        YouTubeSearchLoadingCard()
                    }
                }
                is YouTubeSearchUiState.Empty -> {
                    if (filteredOwnerVideos.isEmpty() && filteredFeedVideos.isEmpty()) {
                        item(key = "yt_search_empty") {
                            YouTubeSearchMessageCard(
                                message = stringResource(R.string.yt_search_empty),
                                isError = false,
                            )
                        }
                    }
                }
                is YouTubeSearchUiState.Error -> {
                    item(key = "yt_search_error") {
                        YouTubeSearchMessageCard(
                            message = ytState.message,
                            isError = true,
                            canRetry = ytState.canRetry && ytState.query.isNotBlank(),
                            onRetry = onYouTubeSearchSubmit,
                        )
                    }
                }
                is YouTubeSearchUiState.Success -> {
                    item(key = "yt_search_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Search Results (${ytState.videos.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = GoldHighlight,
                            )
                            TextButton(
                                onClick = {
                                    onSearchQueryChange("")
                                    onYouTubeSearchClear()
                                },
                                modifier = Modifier.testTag("home_yt_clear_results"),
                            ) {
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }
                        }
                    }

                    ytState.videos.forEachIndexed { index, ytVideo ->
                        item(key = "yt_result_${ytVideo.videoId}") {
                            YouTubeSearchResultCard(
                                video = ytVideo,
                                onClick = { onOpenYouTubeVideo(ytVideo) },
                            )
                        }
                        if ((index + 1) % 3 == 0) {
                            item(key = "yt_result_ad_$index") {
                                InlineFeedAdCard(
                                    activeAd = uiState.activeInlineAd(),
                                    onWatchAd = onWatchCompanyAd,
                                    onWatchRewardedAd = onWatchRewardedAd,
                                    onContactForAd = onOpenCompanyAdPage,
                                )
                            }
                        }
                    }
                }
            }

            // 5. All Videos 1-by-1 Vertical Feed (Owner Approved Videos + Playable YouTube Feed) + Interleaved Ads
            val showDefaultFeed = uiState.youtubeSearchState !is YouTubeSearchUiState.Success
            if (filteredOwnerVideos.isNotEmpty() || (showDefaultFeed && filteredFeedVideos.isNotEmpty())) {
                item(key = "home_all_videos_heading") {
                    Text(
                        text = stringResource(R.string.home_featured_videos),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                    )
                }

                var combinedIndex = 0
                filteredOwnerVideos.forEach { video ->
                    val adIndex = combinedIndex
                    item(key = "home_owner_video_${video.id}") {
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
                        )
                    }
                    combinedIndex++
                    if (combinedIndex % 3 == 0) {
                        item(key = "home_owner_inline_ad_$adIndex") {
                            InlineFeedAdCard(
                                activeAd = uiState.activeInlineAd(),
                                onWatchAd = onWatchCompanyAd,
                                onWatchRewardedAd = onWatchRewardedAd,
                                onContactForAd = onOpenCompanyAdPage,
                            )
                        }
                    }
                }

                if (showDefaultFeed) {
                    filteredFeedVideos.forEach { ytVideo ->
                        val adIndex = combinedIndex
                        item(key = "home_feed_yt_${ytVideo.videoId}") {
                            YouTubeSearchResultCard(
                                video = ytVideo,
                                onClick = { onOpenYouTubeVideo(ytVideo) },
                            )
                        }
                        combinedIndex++
                        if (combinedIndex % 3 == 0) {
                            item(key = "home_feed_inline_ad_$adIndex") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    InlineFeedAdCard(
                                        activeAd = uiState.activeInlineAd(),
                                        onWatchAd = onWatchCompanyAd,
                                        onWatchRewardedAd = onWatchRewardedAd,
                                        onContactForAd = onOpenCompanyAdPage,
                                    )
                                    AdMobBannerAdBar(bannerAdUnitId = uiState.admobBannerId)
                                }
                            }
                        }
                    }
                }

                if (uiState.isLoadingMoreFeed) {
                    item(key = "home_loading_more_feed") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                                .testTag("home_loading_more_feed"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = GoldBright,
                                strokeWidth = 2.5.dp,
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            Text(
                                text = "Aur videos aur ads load ho rahe hain…",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD1D5DB),
                            )
                        }
                    }
                } else if (!uiState.loadMoreErrorMessage.isNullOrBlank()) {
                    item(key = "home_load_more_error") {
                        YouTubeSearchMessageCard(
                            message = uiState.loadMoreErrorMessage,
                            isError = true,
                            canRetry = true,
                            onRetry = onRetryLoadMoreFeed,
                            modifier = Modifier.testTag("home_load_more_error_card"),
                        )
                    }
                }
            } else if (uiState.isLoadingMoreFeed) {
                item(key = "home_search_loading_more") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                            .testTag("home_loading_more_feed"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = GoldBright,
                            strokeWidth = 2.5.dp,
                        )
                        Spacer(modifier = Modifier.size(10.dp))
                        Text(
                            text = "Aur videos load ho rahe hain…",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD1D5DB),
                        )
                    }
                }
            } else if (!uiState.loadMoreErrorMessage.isNullOrBlank()) {
                item(key = "home_search_load_more_error") {
                    YouTubeSearchMessageCard(
                        message = uiState.loadMoreErrorMessage,
                        isError = true,
                        canRetry = true,
                        onRetry = onRetryLoadMoreFeed,
                        modifier = Modifier.testTag("home_load_more_error_card"),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppSharePlatformsDialog(
    onSelectPlatform: (SocialPlatform) -> Unit,
    onShareAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141414),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFD1D5DB),
        modifier = Modifier.testTag("home_share_platforms_dialog"),
        title = {
            Text(
                text = stringResource(R.string.share_all_cta),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = GoldHighlight,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.referral_rules_note),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFF86EFAC),
                )

                SharePlatformButton(
                    label = stringResource(R.string.share_whatsapp_cta),
                    icon = Icons.Rounded.Share,
                    containerColor = Color(0xFF25D366),
                    contentColor = Color.Black,
                    testTag = "share_dialog_whatsapp",
                    onClick = { onSelectPlatform(SocialPlatform.WHATSAPP) },
                )
                SharePlatformButton(
                    label = stringResource(R.string.share_facebook_cta),
                    icon = Icons.Rounded.Public,
                    containerColor = Color(0xFF1877F2),
                    contentColor = Color.White,
                    testTag = "share_dialog_facebook",
                    onClick = { onSelectPlatform(SocialPlatform.FACEBOOK) },
                )
                SharePlatformButton(
                    label = stringResource(R.string.share_instagram_cta),
                    icon = Icons.Rounded.Campaign,
                    containerColor = Color(0xFFE1306C),
                    contentColor = Color.White,
                    testTag = "share_dialog_instagram",
                    onClick = { onSelectPlatform(SocialPlatform.INSTAGRAM) },
                )
                SharePlatformButton(
                    label = stringResource(R.string.share_youtube_cta),
                    icon = Icons.Rounded.Tv,
                    containerColor = Color(0xFFFF0000),
                    contentColor = Color.White,
                    testTag = "share_dialog_youtube",
                    onClick = { onSelectPlatform(SocialPlatform.YOUTUBE) },
                )
                SharePlatformButton(
                    label = "Other Apps Me Share Karein",
                    icon = Icons.Rounded.PlayCircle,
                    containerColor = GoldBright,
                    contentColor = Color.Black,
                    testTag = "share_dialog_all_apps",
                    onClick = onShareAll,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.player_close),
                    color = GoldHighlight,
                )
            }
        },
    )
}

@Composable
private fun SharePlatformButton(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag(testTag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.size(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
