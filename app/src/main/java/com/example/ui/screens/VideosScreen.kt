package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ShareAndInstallHelper
import com.example.data.SocialPlatform
import com.example.model.RewardsUiState
import com.example.model.VideoCategory
import com.example.model.VideoItem
import com.example.ui.components.InlineFeedAdCard
import com.example.ui.components.YouTubeVideoCard
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight

@Composable
fun VideosScreen(
    uiState: RewardsUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (VideoCategory) -> Unit,
    onWatchVideo: (VideoItem) -> Unit,
    onToggleLikeVideo: (VideoItem) -> Unit,
    onToggleSubscribeChannel: (String) -> Unit,
    onShareVideo: (VideoItem) -> Unit,
    onShareVideoToPlatform: (VideoItem, SocialPlatform) -> Unit = { v, _ -> onShareVideo(v) },
    onOpenComments: (VideoItem) -> Unit,
    onWatchCompanyAd: () -> Unit,
    onOpenCompanyAdPage: () -> Unit,
    onOpenSubmitVideoPage: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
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
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .testTag("videos_screen"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.videos_header),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.videos_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Always-visible APNI VIDEO LAGWAO button (opens SubmitVideoScreen form)
                Button(
                    onClick = onOpenSubmitVideoPage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("videos_send_own_video_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF25D366),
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

                // Prominent YouTube-style Search Bar
                YoutubeStyleSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = onSearchQueryChange,
                )
            }

            // Strictly Entertainment Category Chips (NO Bhakti/Puja/Dharm)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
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
                            .testTag("filter_chip_${category.name.lowercase()}"),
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

            if (filteredVideos.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("videos_empty_real_state"),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
                        border = BorderStroke(1.5.dp, GoldBright),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF262626)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VideoLibrary,
                                    contentDescription = null,
                                    tint = GoldHighlight,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                            Text(
                                text = if (uiState.videos.isEmpty()) {
                                    stringResource(R.string.empty_videos_title)
                                } else {
                                    stringResource(R.string.search_no_results)
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.empty_videos_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD1D5DB),
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = onOpenSubmitVideoPage,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldBright,
                                    contentColor = Color.Black,
                                ),
                            ) {
                                Text(
                                    text = "${stringResource(R.string.send_own_video_cta)} (WhatsApp)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    filteredVideos.forEachIndexed { index, video ->
                        item(key = "vid_${video.id}") {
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
                            item(key = "vid_inline_ad_$index") {
                                InlineFeedAdCard(
                                    activeAd = uiState.activeCompanyAd,
                                    interstitialAdId = uiState.admobInterstitialId,
                                    onWatchAd = onWatchCompanyAd,
                                    onContactForAd = onOpenCompanyAdPage,
                                )
                            }
                        }
                    }

                    if (filteredVideos.any { it.isSample }) {
                        item(key = "vid_sample_notice") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("videos_sample_notice_card"),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1F1600)),
                                border = BorderStroke(1.5.dp, GoldBright),
                            ) {
                                Text(
                                    text = stringResource(R.string.sample_videos_footer_note),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = GoldHighlight,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun YoutubeStyleSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = stringResource(R.string.search_placeholder),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = Color.White,
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("search_clear_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        tint = Color.White,
                    )
                }
            }
        } else null,
        singleLine = true,
        shape = RoundedCornerShape(50),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color(0xFF1A1A1A),
            unfocusedContainerColor = Color(0xFF141414),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedPlaceholderColor = Color(0xFF9CA3AF),
            unfocusedPlaceholderColor = Color(0xFF9CA3AF),
            focusedBorderColor = Color.White,
            unfocusedBorderColor = Color(0xFF525252),
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("youtube_search_bar"),
    )
}
