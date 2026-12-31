package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight

@Composable
fun BrandLogoBadge(
    size: Dp = 52.dp,
    borderWidth: Dp = 2.5.dp,
    modifier: Modifier = Modifier,
) {
    val logoDescription = stringResource(R.string.cd_app_logo)
    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 6.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(Color.Black)
            .border(
                width = borderWidth,
                brush = Brush.linearGradient(
                    colors = listOf(GoldHighlight, GoldBright),
                ),
                shape = CircleShape,
            )
            .semantics { contentDescription = logoDescription },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_vdpk_logo_1797667948391),
            contentDescription = logoDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .padding(1.dp)
                .clip(CircleShape),
        )
    }
}

@Composable
fun BrandHeaderBar(
    balanceCoins: Int,
    onWalletClick: () -> Unit,
    isLoggedIn: Boolean = true,
    onLoginClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    totalUsersCount: Long = 0L,
    onlineUsersCount: Long = 0L,
    modifier: Modifier = Modifier,
) {
    val walletDesc = stringResource(R.string.cd_wallet_balance)
    // Crisp Pure Black background + Pure White bold title for maximum readability
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("brand_header_bar"),
        color = Color.Black,
        shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandLogoBadge(
                size = 44.dp,
                borderWidth = 2.dp,
                modifier = Modifier.testTag("header_logo"),
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        lineHeight = 18.sp,
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("header_app_title"),
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                    ),
                    color = Color(0xFFE5E7EB),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("header_app_tagline"),
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            if (!isLoggedIn) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onLoginClick)
                        .testTag("header_login_button"),
                    color = GoldBright,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = "Login",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                        ),
                        color = Color.Black,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))
            }

            Surface(
                color = Color(0xFF141414),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFF334155)),
                modifier = Modifier.testTag("header_user_counts_badge"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = stringResource(R.string.header_total_user_count, totalUsersCount),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 9.sp,
                            lineHeight = 11.sp,
                        ),
                        color = Color(0xFFE5E7EB),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("header_total_user_text"),
                    )
                    Text(
                        text = stringResource(R.string.header_online_user_count, onlineUsersCount),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            lineHeight = 11.sp,
                        ),
                        color = Color(0xFF4ADE80),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("header_online_user_text"),
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onWalletClick)
                    .semantics { contentDescription = "$walletDesc $balanceCoins Coins" }
                    .testTag("header_wallet_chip"),
                color = Color.White,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.5.dp, GoldBright),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = EmeraldDeep,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "${balanceCoins}c",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp,
                        ),
                        color = Color.Black,
                        maxLines = 1,
                    )
                }
            }

            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.testTag("header_settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    tint = Color.White,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}
