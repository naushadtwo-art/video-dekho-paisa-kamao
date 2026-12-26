package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.RealCompanyAd
import com.example.model.RewardsUiState
import com.example.model.YouTubeVideoResult
import com.example.model.YouTubeWatchCoinPolicy
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight

@Composable
fun YouTubeHomeSearchBar(
    query: String,
    isLoading: Boolean,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_youtube_search_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
        border = BorderStroke(1.5.dp, GoldBright.copy(alpha = 0.75f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.yt_search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = GoldHighlight,
                        )
                    },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = onClear,
                                modifier = Modifier.testTag("home_youtube_search_clear"),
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
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF0A0A0A),
                        unfocusedContainerColor = Color(0xFF0A0A0A),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedPlaceholderColor = Color(0xFF9CA3AF),
                        unfocusedPlaceholderColor = Color(0xFF9CA3AF),
                        focusedBorderColor = GoldBright,
                        unfocusedBorderColor = Color(0xFF3F3F46),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_youtube_search_input"),
                )

                Button(
                    onClick = onSearchSubmit,
                    enabled = !isLoading,
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("home_youtube_search_button"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldBright,
                        contentColor = Color.Black,
                        disabledContainerColor = Color(0xFF27272A),
                        disabledContentColor = Color(0xFFD4D4D8),
                    ),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.Black,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_yt_search),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = null,
                    tint = GoldHighlight,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = stringResource(R.string.yt_search_coin_rate),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF86EFAC),
                )
            }
        }
    }
}

@Composable
fun YouTubeSearchResultCard(
    video: YouTubeVideoResult,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("yt_search_result_${video.videoId}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
        border = BorderStroke(1.dp, Color(0xFF2E2E32)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color(0xFF0A0A0A)),
            ) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_video),
                        tint = GoldBright,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                ) {
                    Text(
                        text = "+${YouTubeWatchCoinPolicy.COINS_PER_STEP} Coin / ${YouTubeWatchCoinPolicy.SECONDS_PER_COIN}s",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = GoldHighlight,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = video.channelTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD1D5DB),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun YouTubeCompactRelatedCard(
    video: YouTubeVideoResult,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("yt_related_video_${video.videoId}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF17171A)),
        border = BorderStroke(1.dp, Color(0xFF2D2D32)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(126.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black),
            ) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = video.channelTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFD1D5DB),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "+${YouTubeWatchCoinPolicy.COINS_PER_STEP} Coin / ${YouTubeWatchCoinPolicy.SECONDS_PER_COIN}s",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF86EFAC),
                )
            }
        }
    }
}

@Composable
fun YouTubeSearchLoadingCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("yt_search_loading_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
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
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.yt_search_loading),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
            )
        }
    }
}

@Composable
fun YouTubeSearchMessageCard(
    message: String,
    isError: Boolean,
    canRetry: Boolean = false,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag(if (isError) "yt_search_error_card" else "yt_search_empty_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isError) Color(0xFF241414) else Color(0xFF141414),
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isError) Color(0xFFF87171) else Color(0xFF3F3F46),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.VideoLibrary,
                contentDescription = null,
                tint = if (isError) Color(0xFFFCA5A5) else GoldHighlight,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            if (canRetry && onRetry != null) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("yt_search_retry_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldBright,
                        contentColor = Color.Black,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.yt_search_retry),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }
            }
        }
    }
}

private data class ShortsAdSlotItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val rewardCoins: Int,
    val brandTag: String,
    val companyAd: RealCompanyAd? = null,
)

private val defaultBrandShortsAds = listOf(
    ShortsAdSlotItem(
        id = "sponsor_ad_1",
        title = "Trending Brand Ad",
        subtitle = "Official Sponsor • Watch & Earn",
        rewardCoins = RewardsUiState.REWARDED_AD_COINS,
        brandTag = "Brand Partner",
    ),
    ShortsAdSlotItem(
        id = "sponsor_ad_2",
        title = "Featured Company Offer",
        subtitle = "Company Promo • Instant Coins",
        rewardCoins = RewardsUiState.REWARDED_AD_COINS,
        brandTag = "Verified Sponsor",
    ),
    ShortsAdSlotItem(
        id = "sponsor_ad_3",
        title = "Top Store Deal Ad",
        subtitle = "Daily Brand Showcase",
        rewardCoins = RewardsUiState.REWARDED_AD_COINS,
        brandTag = "Shopping & Deals",
    ),
    ShortsAdSlotItem(
        id = "sponsor_ad_4",
        title = "Popular App Promo Ad",
        subtitle = "Sponsor Ad • Coin Reward",
        rewardCoins = RewardsUiState.REWARDED_AD_COINS,
        brandTag = "Featured Ad",
    ),
)

/**
 * YouTube Shorts-style 2-column vertical/portrait Brand & Company Ads grid.
 * Shown directly below Search. Every card is clearly marked "Ad".
 * Filtering works seamlessly when the user searches!
 */
@Composable
fun ShortsAdsTwoColumnSection(
    companyAds: List<RealCompanyAd>,
    searchQuery: String,
    onWatchCompanyAd: (RealCompanyAd) -> Unit,
    onWatchRewardedAd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cleanQ = searchQuery.trim().lowercase()
    val mappedCompanyAds = companyAds
        .filter { it.active }
        .map { ad ->
            ShortsAdSlotItem(
                id = "company_${ad.id}",
                title = ad.companyName,
                subtitle = ad.tagline,
                rewardCoins = ad.rewardCoinsPerView,
                brandTag = ad.planLabel.ifBlank { "Company Ad" },
                companyAd = ad,
            )
        }

    val combined = (mappedCompanyAds + defaultBrandShortsAds).let { all ->
        if (cleanQ.isBlank()) {
            all.take(4)
        } else {
            all.filter { item ->
                item.title.lowercase().contains(cleanQ) ||
                    item.subtitle.lowercase().contains(cleanQ) ||
                    item.brandTag.lowercase().contains(cleanQ)
            }
        }
    }

    if (combined.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("shorts_ads_two_column_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = GoldBright,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = "Ad",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.Black,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = if (cleanQ.isBlank()) "Company & Brand Ads" else "Matching Brand Ads",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                )
            }
            Text(
                text = "+${RewardsUiState.REWARDED_AD_COINS} Coin",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF86EFAC),
            )
        }

        combined.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { slot ->
                    ShortsBrandAdCard(
                        item = slot,
                        onClick = {
                            if (slot.companyAd != null) {
                                onWatchCompanyAd(slot.companyAd)
                            } else {
                                onWatchRewardedAd()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ShortsBrandAdCard(
    item: ShortsAdSlotItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gradientColors = if (item.companyAd != null) {
        listOf(Color(0xFF2B1D00), Color(0xFF141414), Color(0xFF0B0B0B))
    } else {
        listOf(Color(0xFF1D2432), Color(0xFF141414), Color(0xFF0B0B0B))
    }

    Card(
        modifier = modifier
            .aspectRatio(0.76f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("shorts_ad_card_${item.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
        border = BorderStroke(1.5.dp, GoldBright.copy(alpha = 0.75f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(gradientColors))
                .padding(12.dp),
        ) {
            // Top Row: "Ad" pill badge + Coin pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = GoldBright,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.testTag("shorts_ad_badge_${item.id}"),
                ) {
                    Text(
                        text = "Ad",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                        ),
                        color = Color.Black,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }

                Surface(
                    color = Color(0xFF064E3B),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = "+${item.rewardCoins}c",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFF86EFAC),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }

            // Center Play Icon
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(GoldBright.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Ad Chalao",
                    tint = Color.Black,
                    modifier = Modifier.size(30.dp),
                )
            }

            // Bottom Text: Brand tag + Title + Subtitle
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = GoldHighlight,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = item.brandTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldHighlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 18.sp,
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFD1D5DB),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
