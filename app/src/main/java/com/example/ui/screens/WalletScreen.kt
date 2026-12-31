package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ShareAndInstallHelper
import com.example.model.RewardTransaction
import com.example.model.RewardsUiState
import com.example.model.TransactionType
import com.example.model.UserWithdrawalRecord
import com.example.model.WithdrawalStatus
import com.example.model.maskUpiId
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.InkDark
import com.example.ui.theme.OnGoldContainer

@Composable
fun WalletScreen(
    uiState: RewardsUiState,
    onUserWithdrawUpi: (upiId: String) -> Unit,
    loggedInAccountLabel: String = "",
    onSignOutClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val coinProgress = (uiState.userCoins.toFloat() / RewardsUiState.USER_MIN_WITHDRAW_COINS.toFloat())
        .coerceIn(0f, 1f)
    val context = LocalContext.current
    var userUpiInput by rememberSaveable(uiState.userUpiId) {
        mutableStateOf(uiState.userUpiId)
    }
    var showUpiPlain by rememberSaveable { mutableStateOf(false) }
    var showOwnerContactAfterWithdraw by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .testTag("wallet_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.wallet_header),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.wallet_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (loggedInAccountLabel.isNotBlank() && onSignOutClick != null) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallet_account_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = EmeraldBright,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.wallet_account_card_title),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = loggedInAccountLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("wallet_logged_in_label"),
                                )
                            }
                            OutlinedButton(
                                onClick = onSignOutClick,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("wallet_logout_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = stringResource(R.string.wallet_logout_cta),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Main User Coin Balance Card (100 Coin = ₹1, 1000 Coin = ₹10)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_balance_card"),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF0F0F0F), Color(0xFF1F1F1F)),
                                ),
                            )
                            .padding(20.dp),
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
                                Icon(
                                    imageVector = Icons.Rounded.MonetizationOn,
                                    contentDescription = null,
                                    tint = GoldHighlight,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = stringResource(R.string.wallet_coins_label),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                            }
                            Surface(
                                color = GoldBright,
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = stringResource(R.string.wallet_coin_rate),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.Black,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "${uiState.userCoins} Coins",
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 34.sp,
                                    lineHeight = 38.sp,
                                ),
                                color = GoldHighlight,
                                modifier = Modifier.testTag("wallet_coins_amount"),
                            )
                            Text(
                                text = "(₹${uiState.balanceRupees})",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "₹${RewardsUiState.USER_MIN_WITHDRAW_RUPEES} Nikalne ka Progress",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f),
                                )
                                Text(
                                    text = "${uiState.userCoins} / ${RewardsUiState.USER_MIN_WITHDRAW_COINS}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldHighlight,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { coinProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = GoldHighlight,
                                trackColor = Color.White.copy(alpha = 0.25f),
                            )
                        }
                    }
                }
            }

            // Customer Earning Breakdown: Ad se, Video se, Total
            item {
                Customer7030BreakdownCard(uiState = uiState)
            }

            // User UPI Withdrawal Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_user_upi_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (uiState.canUserWithdraw) EmeraldBright else MaterialTheme.colorScheme.outlineVariant,
                    ),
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
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = GoldHighlight,
                            )
                            Text(
                                text = stringResource(R.string.wallet_user_upi_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_withdrawal_conversion_hint"),
                            color = Color(0xFF2B2000),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GoldBright),
                        ) {
                            Text(
                                text = "Coin ka Hisaab: ${RewardsUiState.COINS_PER_RUPEE} Coin = ₹1 • Aapke ${uiState.userCoins} Coin = ₹${uiState.balanceRupees}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = GoldHighlight,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }

                        if (uiState.userUpiId.isNotBlank()) {
                            Text(
                                text = "Saved UPI (Chhupa hua): ${maskUpiId(uiState.userUpiId)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = GoldHighlight,
                                modifier = Modifier.testTag("wallet_saved_upi_masked"),
                            )
                        }

                        OutlinedTextField(
                            value = userUpiInput,
                            onValueChange = { userUpiInput = it },
                            label = { Text(stringResource(R.string.wallet_user_upi_label)) },
                            singleLine = true,
                            visualTransformation = if (showUpiPlain) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(
                                    onClick = { showUpiPlain = !showUpiPlain },
                                    modifier = Modifier.testTag("wallet_upi_visibility_toggle"),
                                ) {
                                    Icon(
                                        imageVector = if (showUpiPlain) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showUpiPlain) "UPI chhupayein" else "UPI dekhein",
                                        tint = GoldHighlight,
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_user_upi_input"),
                            shape = RoundedCornerShape(14.dp),
                        )

                        Text(
                            text = stringResource(R.string.wallet_user_min_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Button(
                            onClick = {
                                if (userUpiInput.isNotBlank()) {
                                    showOwnerContactAfterWithdraw = true
                                }
                                onUserWithdrawUpi(userUpiInput)
                            },
                            enabled = !uiState.isSubmittingWithdrawal &&
                                uiState.canUserWithdraw &&
                                userUpiInput.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("wallet_user_withdraw_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldBright,
                                contentColor = InkDark,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        ) {
                            if (uiState.isSubmittingWithdrawal) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = InkDark,
                                    strokeWidth = 2.5.dp,
                                )
                            } else {
                                Text(
                                    text = if (uiState.canUserWithdraw) {
                                        "${stringResource(R.string.wallet_user_withdraw_cta)} (₹${RewardsUiState.USER_MIN_WITHDRAW_RUPEES})"
                                    } else {
                                        "${RewardsUiState.USER_MIN_WITHDRAW_COINS - uiState.userCoins} Coins aur chahiye"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                )
                            }
                        }
                    }
                }
            }

            if (showOwnerContactAfterWithdraw) {
                item(key = "wallet_owner_contact_after_withdraw") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_owner_contact_card"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, GoldBright),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SupportAgent,
                                        contentDescription = null,
                                        tint = GoldHighlight,
                                    )
                                    Text(
                                        text = stringResource(R.string.wallet_owner_contact_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = GoldHighlight,
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.wallet_owner_contact_intro),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.wallet_owner_contact_whatsapp_number),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = GoldHighlight,
                                )
                                Text(
                                    text = stringResource(R.string.wallet_owner_contact_proof_heading),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.wallet_owner_contact_proof_1),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = stringResource(R.string.wallet_owner_contact_proof_2),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = stringResource(R.string.wallet_owner_contact_proof_3),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = stringResource(R.string.wallet_owner_contact_footer),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = EmeraldBright,
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val prefill = buildString {
                                    append("Namaste Owner, mera payment nahi nikal raha hai.\n")
                                    append("Coins: ${uiState.userCoins}\n")
                                    if (userUpiInput.isNotBlank()) {
                                        append("UPI: ${userUpiInput.trim()}")
                                    }
                                }
                                ShareAndInstallHelper.openWhatsAppChat(
                                    context = context,
                                    phone10Digits = ShareAndInstallHelper.OWNER_CONTACT_NUMBER,
                                    message = prefill,
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("wallet_owner_whatsapp_button"),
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
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.wallet_owner_contact_whatsapp_cta),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            )
                        }
                    }
                }
            }

            // Stats Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatMiniCard(
                        title = stringResource(R.string.wallet_videos_count),
                        value = uiState.videosWatchedCount.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    StatMiniCard(
                        title = stringResource(R.string.wallet_ads_count),
                        value = uiState.adsWatchedCount.toString(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // User Withdrawal Request Status (Malik Approval Status)
            if (uiState.userWithdrawals.isNotEmpty()) {
                item {
                    Text(
                        text = "Withdrawal Approval Status",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                items(uiState.userWithdrawals, key = { "wd_${it.id}" }) { req ->
                    UserWithdrawalStatusRow(req = req)
                }
            }

            // History Header
            item {
                Text(
                    text = stringResource(R.string.wallet_history),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            if (uiState.transactions.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        Text(
                            text = stringResource(R.string.wallet_empty_history),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }
            } else {
                items(uiState.transactions, key = { it.id }) { tx ->
                    TransactionRow(tx = tx)
                }
            }

            // Demo disclaimer
            item {
                Text(
                    text = stringResource(R.string.wallet_demo_info),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun StatMiniCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TransactionRow(tx: RewardTransaction) {
    val icon = when (tx.type) {
        TransactionType.DAILY_BONUS -> Icons.Rounded.CardGiftcard
        TransactionType.VIDEO -> Icons.Rounded.PlayArrow
        TransactionType.AD -> Icons.Rounded.Tv
        TransactionType.TASK -> Icons.Rounded.TaskAlt
        TransactionType.SHARE -> Icons.Rounded.Share
        TransactionType.REFERRAL -> Icons.Rounded.CardGiftcard
        TransactionType.WITHDRAWAL -> Icons.Rounded.Payments
    }
    val isDebit = tx.type == TransactionType.WITHDRAWAL

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isDebit) GoldContainer else EmeraldContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = EmeraldDeep,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = tx.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (isDebit) "-${tx.amountCoins}c" else "+${tx.amountCoins}c",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (isDebit) OnGoldContainer else EmeraldBright,
                )
                val computedRupees = if (tx.amountRupees > 0) tx.amountRupees else tx.amountCoins / RewardsUiState.COINS_PER_RUPEE
                if (computedRupees > 0) {
                    Text(
                        text = if (isDebit) "-₹$computedRupees" else "+₹$computedRupees",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = GoldHighlight,
                    )
                }
            }
        }
    }
}

@Composable
private fun Customer7030BreakdownCard(
    uiState: RewardsUiState,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wallet_earned_breakdown_card"),
        shape = RoundedCornerShape(20.dp),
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
                text = "Aapki Kamai ka Pura Hisab",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color(0xFF86EFAC),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CustomerBreakdownBox(
                    title = "Ad se Mila",
                    coins = uiState.adEarnedCoins,
                    rupees = uiState.adEarnedRupees,
                    containerColor = Color(0xFF1F1F1F),
                    accentColor = Color.White,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wallet_ad_earned_box"),
                )
                CustomerBreakdownBox(
                    title = "Video se Mila",
                    coins = uiState.videoEarnedCoins,
                    rupees = uiState.videoEarnedRupees,
                    containerColor = Color(0xFF1F1F1F),
                    accentColor = Color(0xFF86EFAC),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wallet_video_earned_box"),
                )
                CustomerBreakdownBox(
                    title = "Total Mila",
                    coins = uiState.totalEarnedCoins,
                    rupees = uiState.totalEarnedRupees,
                    containerColor = Color(0xFF2B2000),
                    accentColor = GoldHighlight,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wallet_total_earned_box"),
                )
            }
        }
    }
}

@Composable
private fun CustomerBreakdownBox(
    title: String,
    coins: Int,
    rupees: Int,
    containerColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFD1D5DB),
            maxLines = 1,
        )
        Text(
            text = "${coins}c",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = accentColor,
            maxLines = 1,
        )
        Text(
            text = "₹$rupees",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = GoldHighlight,
            maxLines = 1,
        )
    }
}

@Composable
private fun UserWithdrawalStatusRow(req: UserWithdrawalRecord) {
    val (label, bgColor, fgColor) = when (req.status) {
        WithdrawalStatus.APPROVED -> Triple(
            stringResource(R.string.status_approved_owner),
            Color(0xFF14532D),
            Color(0xFFBBF7D0),
        )
        WithdrawalStatus.REJECTED -> Triple(
            stringResource(R.string.status_rejected_owner),
            Color(0xFF450A0A),
            Color(0xFFFECACA),
        )
        else -> Triple(
            stringResource(R.string.status_pending_owner),
            Color(0xFF422006),
            GoldHighlight,
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("user_withdrawal_status_${req.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = maskUpiId(req.upiId),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
                if (req.maskedPan.isNotBlank() || req.panHolderName.isNotBlank()) {
                    Text(
                        text = buildString {
                            if (req.maskedPan.isNotBlank()) append("PAN: ${req.maskedPan}")
                            if (req.panHolderName.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append(req.panHolderName)
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldHighlight,
                    )
                }
                Text(
                    text = "${req.coinsSpent} Coins • ${req.dateTimeText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD1D5DB),
                )
                Surface(color = bgColor, shape = RoundedCornerShape(50)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = fgColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                text = "₹${req.amountRupees}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = GoldHighlight,
            )
        }
    }
}
