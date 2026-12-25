package com.example.ui.components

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.SocialPlatform
import com.example.model.RealCompanyAd
import com.example.model.VideoComment
import com.example.model.VideoItem
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight

/**
 * Full-width YouTube-style video card with Like, Share, Subscribe, and Comment actions.
 * Uses real server counts (views, likes, comments) and zero fake metrics.
 */
@Composable
fun YouTubeVideoCard(
    video: VideoItem,
    isLiked: Boolean,
    isSubscribed: Boolean,
    onPlayClick: () -> Unit,
    onLikeClick: () -> Unit,
    onShareClick: () -> Unit,
    onSubscribeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onShareToPlatform: (SocialPlatform) -> Unit = { _ -> onShareClick() },
    bannerAdUnitId: String = AdMobConfig.DEFAULT_BANNER_AD_ID,
    modifier: Modifier = Modifier,
) {
    val channelInitial = video.artistOrHero.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "V"

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("video_card_${video.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
        border = BorderStroke(
            width = 1.dp,
            color = if (video.isWatched) EmeraldBright.copy(alpha = 0.55f) else Color(0xFF2F2F33),
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 16:9 YouTube-style Video Thumbnail / Tap-to-Play Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF0A0A0A), Color(0xFF231F10), Color(0xFF111111)),
                        ),
                    )
                    .clickable(onClick = onPlayClick),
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

                // Category badge (top-left)
                Surface(
                    color = Color.Black.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    Text(
                        text = video.category.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = GoldHighlight,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                // Watched badge (top-right)
                if (video.isWatched) {
                    Surface(
                        color = Color(0xFF0F2E1A),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, EmeraldBright),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = stringResource(R.string.videos_watched),
                                tint = EmeraldBright,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.videos_watched),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }
                }

                // Big centered YouTube-style Play button
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(GoldBright.copy(alpha = 0.96f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_video),
                        tint = Color.Black,
                        modifier = Modifier.size(36.dp),
                    )
                }

                // Views + Duration pill (bottom-right)
                Surface(
                    color = Color.Black.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                ) {
                    Text(
                        text = "${video.viewCount} views",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            // Channel Row: Avatar + Title + Subscribe button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(GoldBright),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = channelInitial,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.Black,
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onPlayClick),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 20.sp,
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${video.artistOrHero} • ${video.viewCount} views",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD1D5DB),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = onSubscribeClick,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSubscribed) Color(0xFF262626) else Color.White,
                        contentColor = if (isSubscribed) GoldHighlight else Color.Black,
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .testTag("subscribe_btn_${video.id}"),
                ) {
                    Text(
                        text = stringResource(
                            if (isSubscribed) R.string.yt_subscribed else R.string.yt_subscribe,
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                    )
                }
            }

            HorizontalDivider(color = Color(0xFF262626))

            // Customer Coin Reward Notice below every video
            Surface(
                color = Color(0xFF0D2818),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFF25D366)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("video_reward_strip_${video.id}"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.video_30_percent_notice),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFF86EFAC),
                    )
                    Text(
                        text = if (video.isWatched) {
                            "Is Video par +${video.rewardCoins} Coin aapke Wallet me jud chuka hai ✓"
                        } else {
                            "Is Video ko dekhne par +${video.rewardCoins} Coin milenge"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                }
            }

            // YouTube Action Bar: Like • Comment • Share (all >= 48dp touch targets)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onLikeClick)
                        .testTag("like_btn_${video.id}"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                        contentDescription = stringResource(R.string.yt_like),
                        tint = if (isLiked) GoldBright else Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "  ${if (video.likeCount > 0) video.likeCount else stringResource(R.string.yt_like)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isLiked) GoldHighlight else Color.White,
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onCommentClick)
                        .testTag("comment_btn_${video.id}"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = stringResource(R.string.yt_comment),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "  ${if (video.commentCount > 0) video.commentCount else stringResource(R.string.yt_comment)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onShareClick)
                        .testTag("share_btn_${video.id}"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.yt_share),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "  ${stringResource(R.string.yt_share)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }

            HorizontalDivider(color = Color(0xFF262626))

            // 4 Direct Social Share Buttons under every video (WhatsApp, Facebook, Instagram, YouTube)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VideoPlatformShareButton(
                        platform = SocialPlatform.WHATSAPP,
                        label = stringResource(R.string.share_whatsapp_cta),
                        videoId = video.id,
                        onClick = { onShareToPlatform(SocialPlatform.WHATSAPP) },
                        modifier = Modifier.weight(1f),
                    )
                    VideoPlatformShareButton(
                        platform = SocialPlatform.FACEBOOK,
                        label = stringResource(R.string.share_facebook_cta),
                        videoId = video.id,
                        onClick = { onShareToPlatform(SocialPlatform.FACEBOOK) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VideoPlatformShareButton(
                        platform = SocialPlatform.INSTAGRAM,
                        label = stringResource(R.string.share_instagram_cta),
                        videoId = video.id,
                        onClick = { onShareToPlatform(SocialPlatform.INSTAGRAM) },
                        modifier = Modifier.weight(1f),
                    )
                    VideoPlatformShareButton(
                        platform = SocialPlatform.YOUTUBE,
                        label = stringResource(R.string.share_youtube_cta),
                        videoId = video.id,
                        onClick = { onShareToPlatform(SocialPlatform.YOUTUBE) },
                        modifier = Modifier.weight(1f),
                    )
                }

                // Real Google AdMob Banner AdView right below the video
                AdMobBannerAdBar(
                    bannerAdUnitId = bannerAdUnitId,
                )
            }
        }
    }
}

@Composable
private fun VideoPlatformShareButton(
    platform: SocialPlatform,
    label: String,
    videoId: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(platform.brandColorHex),
            contentColor = Color(platform.contentOnBrand),
        ),
        modifier = modifier
            .height(48.dp)
            .testTag("share_${platform.name.lowercase()}_btn_$videoId"),
    ) {
        Icon(
            imageVector = Icons.Rounded.Share,
            contentDescription = null,
            tint = Color(platform.contentOnBrand),
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = " $label",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Inline Ad card shown automatically after every 3rd video in the YouTube-style feed.
 * Shows an active Company Ad OR triggers a real Google AdMob RewardedAd for coins.
 */
@Composable
fun InlineFeedAdCard(
    activeAd: RealCompanyAd?,
    onWatchAd: () -> Unit,
    onWatchRewardedAd: () -> Unit = onWatchAd,
    onContactForAd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("inline_feed_ad_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = if (activeAd != null) Color(0xFF1F1800) else Color(0xFF0D141F)),
        border = BorderStroke(1.5.dp, if (activeAd != null) GoldBright else Color(0xFF3B82F6)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = GoldBright,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = if (activeAd != null) stringResource(R.string.inline_ad_badge) else "REWARDED VIDEO AD",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.Black,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = "Poora Ad = +${activeAd?.rewardCoinsPerView ?: com.example.model.RewardsUiState.AD_WATCH_REWARD_COINS} Coin",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color(0xFF86EFAC),
                )
            }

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
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeAd?.companyName ?: "Rewarded Video Ad Dekho",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                    )
                    Text(
                        text = activeAd?.tagline ?: "Poora ad dekhne par hi +${com.example.model.RewardsUiState.AD_WATCH_REWARD_COINS} Coins milenge (beech me band karne par nahi)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF93C5FD),
                    )
                }
            }

            Text(
                text = stringResource(R.string.ad_30_percent_notice),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF86EFAC),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = if (activeAd != null) onWatchAd else onWatchRewardedAd,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("inline_watch_ad_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldBright,
                        contentColor = Color.Black,
                    ),
                ) {
                    Text(
                        text = if (activeAd != null) {
                            "Ad Dekho (+${activeAd.rewardCoinsPerView} Coin)"
                        } else {
                            com.example.model.RewardsUiState.REWARDED_AD_BUTTON_LABEL
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
                OutlinedButton(
                    onClick = onContactForAd,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, Color.White),
                ) {
                    Text(
                        text = "Apna Ad Lagao",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Interactive YouTube-style Comments dialog backed by Firestore realVideos/{videoId}/comments.
 */
@Composable
fun VideoCommentsDialog(
    video: VideoItem,
    comments: List<VideoComment>,
    onPostComment: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(video.id) { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(min = 280.dp, max = 560.dp)
                .testTag("video_comments_dialog"),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
            border = BorderStroke(1.5.dp, GoldBright),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${stringResource(R.string.yt_comments_title)} (${comments.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                        Text(
                            text = video.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD1D5DB),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("comments_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.player_close),
                            tint = Color.White,
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFF2F2F33))

                if (comments.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.yt_comment_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFD1D5DB),
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(comments, key = { it.id }) { comment ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF1F1F1F),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = comment.authorName,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = GoldHighlight,
                                        )
                                        Text(
                                            text = comment.timeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF9CA3AF),
                                        )
                                    }
                                    Text(
                                        text = comment.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 400) draft = it },
                        placeholder = { Text(stringResource(R.string.yt_comment_hint)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("comments_input_field"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = GoldBright,
                            unfocusedBorderColor = Color(0xFF525252),
                        ),
                    )
                    IconButton(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onPostComment(draft.trim())
                                draft = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(GoldBright)
                            .testTag("comments_send_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = "Send comment",
                            tint = Color.Black,
                        )
                    }
                }
            }
        }
    }
}
