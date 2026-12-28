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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.example.model.AdSubmissionItem
import com.example.model.AdminPayoutSettings
import com.example.model.AdminState
import com.example.model.AdminWithdrawalRecord
import com.example.model.RealCompanyAd
import com.example.model.UserWithdrawalRecord
import com.example.model.VideoCategory
import com.example.model.VideoItem
import com.example.model.VideoSubmissionItem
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
fun AdminScreen(
    adminState: AdminState,
    realVideos: List<VideoItem>,
    companyAds: List<RealCompanyAd>,
    admobBannerId: String = "ca-app-pub-4921129563955917/2372802760",
    admobInterstitialId: String = "ca-app-pub-4921129563955917/4839799954",
    admobRewardedId: String = "ca-app-pub-4921129563955917/2488134639",
    onSaveAdMobIds: (bannerId: String, interstitialId: String, rewardedId: String) -> Unit = { _, _, _ -> },
    onSetupPin: (pin: String, phone: String) -> Unit,
    onUnlockWithPin: (pin: String, phone: String) -> Unit,
    onChangePassword: (current: String, newPass: String, confirm: String) -> String? = { _, _, _ -> null },
    onLockPanel: () -> Unit,
    onSaveSettings: (AdminPayoutSettings) -> Unit,
    onWithdrawClick: () -> Unit,
    onApproveUserRequest: (UserWithdrawalRecord) -> Unit,
    onRejectUserRequest: (UserWithdrawalRecord) -> Unit,
    onAddRealVideo: (title: String, artistOrHero: String, category: VideoCategory, videoUrl: String) -> Unit,
    onDeleteRealVideo: (String) -> Unit,
    onToggleVideoActive: (videoId: String, active: Boolean) -> Unit = { _, _ -> },
    onPublishCompanyAd: (
        companyName: String,
        tagline: String,
        contactOrUrl: String,
        planLabel: String,
        rewardCoinsPerView: Int,
        mediaUrl: String,
        placement: String,
        durationDays: Int,
    ) -> Unit,
    onDeleteCompanyAd: (String) -> Unit,
    onToggleAdActive: (adId: String, active: Boolean) -> Unit = { _, _ -> },
    onReviewVideoSubmission: (VideoSubmissionItem, Boolean) -> Unit = { _, _ -> },
    onApproveAdForPayment: (AdSubmissionItem) -> Unit = {},
    onReviewAdSubmission: (AdSubmissionItem, Boolean, String, String) -> Unit = { _, _, _, _ -> },
    onMarkFakeUtrAd: (AdSubmissionItem) -> Unit = {},
    onToggleUserBlocked: (userId: String, blocked: Boolean) -> Unit = { _, _ -> },
    onDismissWithdrawalBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!adminState.isUnlocked) {
        AdminPinGate(
            hasPinConfigured = adminState.hasPinConfigured,
            pinError = adminState.pinError,
            onSetupPin = onSetupPin,
            onUnlockWithPin = onUnlockWithPin,
            modifier = modifier,
        )
        return
    }

    var showPaymentApprovalPage by rememberSaveable { mutableStateOf(false) }

    if (showPaymentApprovalPage) {
        AdminPaymentApprovalPage(
            submissions = adminState.pendingAdSubmissions,
            onBack = { showPaymentApprovalPage = false },
            onApproveForPayment = onApproveAdForPayment,
            onApprove = { item, placement, mediaUrl -> onReviewAdSubmission(item, true, placement, mediaUrl) },
            onReject = { item -> onReviewAdSubmission(item, false, com.example.model.AdPlacement.ALL, "") },
            onMarkFakeUtrAd = onMarkFakeUtrAd,
            modifier = modifier,
        )
        return
    }

    var ownerName by rememberSaveable(adminState.payoutSettings.ownerName) {
        mutableStateOf(adminState.payoutSettings.ownerName)
    }
    var bankAccount by rememberSaveable(adminState.payoutSettings.bankAccountNumber) {
        mutableStateOf(adminState.payoutSettings.bankAccountNumber)
    }
    var ifscCode by rememberSaveable(adminState.payoutSettings.ifscCode) {
        mutableStateOf(adminState.payoutSettings.ifscCode)
    }
    var upiOrPhonePe by rememberSaveable(adminState.payoutSettings.upiOrPhonePe) {
        mutableStateOf(adminState.payoutSettings.upiOrPhonePe)
    }
    var showBankPlain by rememberSaveable { mutableStateOf(false) }
    var showUpiPlain by rememberSaveable { mutableStateOf(false) }

    if (adminState.withdrawalSuccessBanner != null) {
        AlertDialog(
            onDismissRequest = onDismissWithdrawalBanner,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = EmeraldBright,
                    modifier = Modifier.size(40.dp),
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.admin_withdraw_title),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = adminState.withdrawalSuccessBanner,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = GoldHighlight,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.admin_withdraw_demo_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onDismissWithdrawalBanner,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                    ),
                    modifier = Modifier.testTag("admin_withdraw_dialog_ok"),
                ) {
                    Text("Theek Hai")
                }
            },
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .testTag("admin_dashboard_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Admin Header Banner
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF141414))
                            .padding(18.dp),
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
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(GoldBright),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = Color.Black,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.malik_control_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                        ),
                                        color = Color.White,
                                    )
                                    Text(
                                        text = stringResource(R.string.malik_control_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f),
                                    )
                                }
                            }
                            TextButton(
                                onClick = onLockPanel,
                                modifier = Modifier.testTag("admin_lock_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = GoldHighlight,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(
                                    text = stringResource(R.string.admin_lock_button),
                                    color = GoldHighlight,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }

                        Surface(
                            color = Color.Black.copy(alpha = 0.24f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GoldHighlight.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = stringResource(R.string.admin_owner_share_banner),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }

            // Malik Summary Badges (Pending Videos, Pending Ads, Aaj Kamai)
            item {
                MalikSummaryBadgesRow(
                    pendingVideos = adminState.pendingVideosCount,
                    pendingAds = adminState.pendingAdsCount,
                    todayEarningRupees = adminState.todayEarningRupees,
                )
            }

            // NAYE PAYMENT CHECK KARO — Dedicated City Dost Style Payment Approval Page Launcher
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_payment_check_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1F1600)),
                    border = BorderStroke(2.dp, GoldBright),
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
                                    text = stringResource(R.string.admin_payment_check_cta),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = GoldHighlight,
                                )
                                Text(
                                    text = stringResource(R.string.admin_payment_check_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                )
                            }
                            Surface(
                                color = if (adminState.pendingAdsCount > 0) GoldBright else Color(0xFF262626),
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = "${adminState.pendingAdsCount} Pending",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (adminState.pendingAdsCount > 0) Color.Black else Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Button(
                            onClick = { showPaymentApprovalPage = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("admin_open_payment_approval_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldBright,
                                contentColor = Color.Black,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = "${stringResource(R.string.admin_payment_check_cta)} (${adminState.pendingAdsCount})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            )
                        }
                    }
                }
            }

            // 3 Automatic Read-Only Hisab Cards
            item {
                Malik7030BreakdownSection(adminState = adminState)
            }

            // Malik Kamai Breakdown Grid (Aaj AdMob se Kamai, Aaj Company Ad se Kamai, Total Kamai)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AdminStatCard(
                            title = stringResource(R.string.admin_stat_admob_today),
                            value = "₹${adminState.todayAdmobEarningRupees}",
                            icon = Icons.Rounded.Tv,
                            highlightGold = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_stat_admob_today"),
                        )
                        AdminStatCard(
                            title = stringResource(R.string.admin_stat_company_today),
                            value = "₹${adminState.todayCompanyAdEarningRupees}",
                            icon = Icons.Rounded.Campaign,
                            highlightGold = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_stat_company_today"),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AdminStatCard(
                            title = stringResource(R.string.admin_stat_total_kamai),
                            value = "₹${adminState.totalEarningRupees}",
                            icon = Icons.Rounded.CurrencyRupee,
                            highlightGold = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_stat_total_earn"),
                        )
                        AdminStatCard(
                            title = stringResource(R.string.admin_stat_opens_today),
                            value = "${adminState.todayAppOpens} • ${adminState.todayAdsWatched} Ads",
                            icon = Icons.Rounded.Groups,
                            highlightGold = false,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_stat_opens"),
                        )
                    }
                }
            }

            // Paise Nikalo Card (active ONLY when available > ₹500)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_withdraw_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = 1.5.dp,
                        color = if (adminState.canWithdraw) GoldBright else MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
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
                                    imageVector = Icons.Rounded.Payments,
                                    contentDescription = null,
                                    tint = GoldHighlight,
                                )
                                Text(
                                    text = stringResource(R.string.admin_withdraw_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Surface(
                                color = if (adminState.canWithdraw) GoldBright else Color(0xFF262626),
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = if (adminState.canWithdraw) "No Limit!" else "₹0 Balance",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (adminState.canWithdraw) Color.Black else Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Text(
                            text = "Nikalne Yogya Balance: ₹${adminState.availableBalanceRupees}",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            modifier = Modifier.testTag("admin_available_balance"),
                        )

                        Text(
                            text = "Saved Payout UPI (Locked): ${maskUpiId(adminState.payoutSettings.upiOrPhonePe)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = GoldHighlight,
                            modifier = Modifier.testTag("admin_masked_payout_summary"),
                        )

                        Text(
                            text = stringResource(R.string.admin_withdraw_no_limit_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Button(
                            onClick = onWithdrawClick,
                            enabled = adminState.canWithdraw,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("admin_withdraw_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldBright,
                                contentColor = InkDark,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        ) {
                            Text(
                                text = if (adminState.canWithdraw) {
                                    "${stringResource(R.string.admin_withdraw_button)} (₹${adminState.availableBalanceRupees})"
                                } else {
                                    "${stringResource(R.string.admin_withdraw_button)} (₹0)"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            )
                        }
                    }
                }
            }

            // User Withdrawal Approval Queue (Har Request Pehle Malik Ko Dikhe — YES dabane par hi paisa jaye!)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.owner_approval_section_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                        Text(
                            text = stringResource(R.string.owner_approval_section_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD1D5DB),
                        )
                    }
                    Surface(
                        color = if (adminState.pendingApprovalCount > 0) GoldBright else Color(0xFF262626),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = "${adminState.pendingApprovalCount} Pending",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (adminState.pendingApprovalCount > 0) Color.Black else Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (adminState.pendingUserRequests.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = stringResource(R.string.owner_approval_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(adminState.pendingUserRequests, key = { "approve_${it.id}" }) { req ->
                    OwnerApprovalRequestCard(
                        req = req,
                        onApprove = { onApproveUserRequest(req) },
                        onReject = { onRejectUserRequest(req) },
                    )
                }
            }

            // Pending Videos Queue (Approve / Reject)
            item {
                PendingVideosQueueCard(
                    submissions = adminState.pendingVideoSubmissions,
                    onReview = onReviewVideoSubmission,
                )
            }

            // Change Admin Password Card (strictly inside unlocked Admin Panel)
            item {
                AdminChangePasswordCard(onChangePassword = onChangePassword)
            }

            // Pending Ads Queue (2-Stage: Content Review -> Payment Unlock -> Final Approval)
            item {
                PendingAdsQueueCard(
                    submissions = adminState.pendingAdSubmissions,
                    onApproveForPayment = onApproveAdForPayment,
                    onReview = onReviewAdSubmission,
                    onMarkFakeUtrAd = onMarkFakeUtrAd,
                )
            }

            // Malik Only: Publish & Toggle Live Videos (Band / Chalu / Delete)
            item {
                ManageRealVideosCard(
                    videos = realVideos,
                    onAddRealVideo = onAddRealVideo,
                    onToggleVideoActive = onToggleVideoActive,
                    onDeleteRealVideo = onDeleteRealVideo,
                )
            }

            // Malik Only: Publish & Toggle Live Company Ads (CHALU vs BAND/EXPIRED + Placement + 1/7/30 Din)
            item {
                ManageRealCompanyAdsCard(
                    ads = companyAds,
                    onPublishCompanyAd = onPublishCompanyAd,
                    onToggleAdActive = onToggleAdActive,
                    onDeleteCompanyAd = onDeleteCompanyAd,
                )
            }

            // Users Control (Block / Unblock)
            item {
                ManageUsersControlCard(
                    users = adminState.managedUsers,
                    onToggleUserBlocked = onToggleUserBlocked,
                )
            }

            // Google AdMob IDs Card (Asli AdMob Unit IDs)
            item {
                ManageAdMobIdsCard(
                    bannerId = admobBannerId,
                    interstitialId = admobInterstitialId,
                    rewardedId = admobRewardedId,
                    onSave = onSaveAdMobIds,
                )
            }

            // Mera Payout Setting Form
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_payout_settings_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalance,
                                contentDescription = null,
                                tint = GoldHighlight,
                            )
                            Text(
                                text = stringResource(R.string.admin_payout_settings_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it },
                            label = { Text(stringResource(R.string.admin_label_name)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_input_name"),
                            shape = RoundedCornerShape(14.dp),
                        )

                        OutlinedTextField(
                            value = bankAccount,
                            onValueChange = { input -> bankAccount = input.filter { it.isDigit() } },
                            label = { Text(stringResource(R.string.admin_label_bank)) },
                            singleLine = true,
                            visualTransformation = if (showBankPlain) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(
                                    onClick = { showBankPlain = !showBankPlain },
                                    modifier = Modifier.testTag("admin_bank_visibility_toggle"),
                                ) {
                                    Icon(
                                        imageVector = if (showBankPlain) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showBankPlain) "Bank account chhupayein" else "Bank account dekhein",
                                        tint = GoldHighlight,
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_input_bank"),
                            shape = RoundedCornerShape(14.dp),
                        )

                        OutlinedTextField(
                            value = ifscCode,
                            onValueChange = { ifscCode = it.uppercase().take(11) },
                            label = { Text(stringResource(R.string.admin_label_ifsc)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_input_ifsc"),
                            shape = RoundedCornerShape(14.dp),
                        )

                        OutlinedTextField(
                            value = upiOrPhonePe,
                            onValueChange = { upiOrPhonePe = it },
                            label = { Text(stringResource(R.string.admin_label_upi)) },
                            placeholder = { Text("UPI ID / PhonePe number") },
                            singleLine = true,
                            visualTransformation = if (showUpiPlain) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(
                                    onClick = { showUpiPlain = !showUpiPlain },
                                    modifier = Modifier.testTag("admin_upi_visibility_toggle"),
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
                                .testTag("admin_input_upi"),
                            shape = RoundedCornerShape(14.dp),
                        )

                        Button(
                            onClick = {
                                onSaveSettings(
                                    AdminPayoutSettings(
                                        ownerName = ownerName,
                                        bankAccountNumber = bankAccount,
                                        ifscCode = ifscCode,
                                        upiOrPhonePe = upiOrPhonePe,
                                    ),
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("admin_save_settings_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = stringResource(R.string.admin_save_settings),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }

                        Surface(
                            color = GoldContainer,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = EmeraldDeep,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(R.string.admin_withdraw_demo_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnGoldContainer,
                                )
                            }
                        }
                    }
                }
            }

            // Withdrawal History Header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = GoldHighlight,
                    )
                    Text(
                        text = stringResource(R.string.admin_history_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            if (adminState.withdrawalHistory.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        Text(
                            text = stringResource(R.string.admin_history_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            } else {
                items(adminState.withdrawalHistory, key = { it.id }) { rec ->
                    AdminWithdrawalRow(rec = rec)
                }
            }
        }
    }
}

@Composable
private fun AdminPinGate(
    hasPinConfigured: Boolean,
    pinError: String?,
    onSetupPin: (pin: String, phone: String) -> Unit,
    onUnlockWithPin: (pin: String, phone: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var phoneInput by rememberSaveable { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    val digitsOnly = phoneInput.filter(Char::isDigit).takeLast(10)

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .testTag("admin_pin_gate"),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(2.dp, GoldBright),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(GoldBright),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(34.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.malik_control_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = if (hasPinConfigured) {
                        "Admin Panel kholne ke liye Owner number aur sahi password dalein."
                    } else {
                        "Pehli baar apna surakshit Admin Password banayein (kam se kam 4 akshar/number)."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { input -> phoneInput = input.filter { it.isDigit() }.take(10) },
                    label = { Text(stringResource(R.string.malik_login_phone_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_phone_input"),
                    shape = RoundedCornerShape(14.dp),
                )

                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { if (it.length <= 32) passwordInput = it },
                    label = { Text(if (hasPinConfigured) "Admin Password" else "Naya Admin Password Banayein") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showPassword) "Password chhupayein" else "Password dikhayein",
                            )
                        }
                    },
                    isError = pinError != null,
                    supportingText = if (pinError != null) {
                        { Text(pinError, color = MaterialTheme.colorScheme.error) }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_pin_input"),
                    shape = RoundedCornerShape(14.dp),
                )

                Button(
                    onClick = {
                        if (hasPinConfigured) onUnlockWithPin(passwordInput, digitsOnly)
                        else onSetupPin(passwordInput, digitsOnly)
                        passwordInput = ""
                    },
                    enabled = digitsOnly.length == 10 && passwordInput.trim().length >= 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("admin_pin_submit_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                        disabledContainerColor = Color(0xFF262626),
                        disabledContentColor = Color(0xFF9CA3AF),
                    ),
                ) {
                    Text(
                        text = if (hasPinConfigured) "Panel Kholo" else "Password Save & Kholo",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminChangePasswordCard(
    onChangePassword: (current: String, newPass: String, confirm: String) -> String?,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var currentPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_change_password_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = GoldHighlight,
                    )
                    Text(
                        text = "Admin Password Badlein",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                    )
                }
                TextButton(
                    onClick = { expanded = !expanded; feedback = null },
                    modifier = Modifier.testTag("admin_toggle_change_password_button"),
                ) {
                    Text(if (expanded) "Band Karein" else "Badlein", color = GoldHighlight)
                }
            }

            if (expanded) {
                OutlinedTextField(
                    value = currentPass,
                    onValueChange = { currentPass = it; feedback = null },
                    label = { Text("Purana Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_current_password_input"),
                    shape = RoundedCornerShape(12.dp),
                )
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it; feedback = null },
                    label = { Text("Naya Password (min 4)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_new_password_input"),
                    shape = RoundedCornerShape(12.dp),
                )
                OutlinedTextField(
                    value = confirmPass,
                    onValueChange = { confirmPass = it; feedback = null },
                    label = { Text("Naya Password Dobara Dalein") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_confirm_password_input"),
                    shape = RoundedCornerShape(12.dp),
                )
                if (!feedback.isNullOrBlank()) {
                    Text(
                        text = feedback.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isError) Color(0xFFFCA5A5) else Color(0xFF86EFAC),
                    )
                }
                Button(
                    onClick = {
                        val err = onChangePassword(currentPass, newPass, confirmPass)
                        if (err != null) {
                            isError = true
                            feedback = err
                        } else {
                            isError = false
                            feedback = "Password safaltapoorvak badal gaya!"
                            currentPass = ""
                            newPass = ""
                            confirmPass = ""
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_save_new_password_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = Color.Black),
                ) {
                    Text("Naya Password Save Karein", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun AdminStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    highlightGold: Boolean,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlightGold) GoldContainer else EmeraldContainer,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (highlightGold) GoldBright else EmeraldBright.copy(alpha = 0.5f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (highlightGold) GoldBright else EmeraldDeep),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlightGold) EmeraldDeep else GoldHighlight,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp,
                ),
                color = if (highlightGold) OnGoldContainer else EmeraldDeep,
                maxLines = 1,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = if (highlightGold) OnGoldContainer else EmeraldDeep,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun AdminWithdrawalRow(rec: AdminWithdrawalRecord) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_withdrawal_row_${rec.id}"),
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
                    .background(GoldContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Payments,
                    contentDescription = null,
                    tint = EmeraldDeep,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rec.destination,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${rec.dateTimeText} • ${rec.status}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "₹${rec.amountRupees}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = GoldHighlight,
            )
        }
    }
}

@Composable
private fun OwnerApprovalRequestCard(
    req: UserWithdrawalRecord,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    val isPending = req.status == WithdrawalStatus.PENDING_OWNER_APPROVAL
    val statusText = when (req.status) {
        WithdrawalStatus.APPROVED -> stringResource(R.string.status_approved_owner)
        WithdrawalStatus.REJECTED -> stringResource(R.string.status_rejected_owner)
        else -> stringResource(R.string.status_pending_owner)
    }
    val statusColor = when (req.status) {
        WithdrawalStatus.APPROVED -> Color(0xFF4ADE80)
        WithdrawalStatus.REJECTED -> Color(0xFFF87171)
        else -> GoldHighlight
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("owner_approval_card_${req.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isPending) 1.5.dp else 1.dp,
            color = if (isPending) GoldBright else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            var revealUserUpi by rememberSaveable(req.id) { mutableStateOf(false) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (revealUserUpi) req.upiId else maskUpiId(req.upiId),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                        IconButton(
                            onClick = { revealUserUpi = !revealUserUpi },
                            modifier = Modifier.testTag("owner_approval_upi_toggle_${req.id}"),
                        ) {
                            Icon(
                                imageVector = if (revealUserUpi) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (revealUserUpi) "User UPI chhupayein" else "User UPI dekhein",
                                tint = GoldHighlight,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Text(
                        text = "${req.coinsSpent} Coins • ${req.dateTimeText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD1D5DB),
                    )
                    if (req.maskedPan.isNotBlank() || req.panHolderName.isNotBlank() || req.bankAccountHolderName.isNotBlank()) {
                        Text(
                            text = buildString {
                                if (req.maskedPan.isNotBlank()) append("PAN: ${req.maskedPan}")
                                if (req.panHolderName.isNotBlank()) {
                                    if (isNotEmpty()) append(" • ")
                                    append("PAN Naam: ${req.panHolderName}")
                                }
                                if (req.bankAccountHolderName.isNotBlank()) {
                                    if (isNotEmpty()) append(" • ")
                                    append("Bank Naam: ${req.bankAccountHolderName}")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = GoldHighlight,
                        )
                    }
                }
                Text(
                    text = "₹${req.amountRupees}",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = GoldHighlight,
                )
            }

            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = statusColor,
            )

            if (isPending) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onApprove,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("owner_approve_yes_${req.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldBright,
                            contentColor = Color.Black,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.owner_approval_yes_cta),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = onReject,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("owner_approve_reject_${req.id}"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFF87171)),
                    ) {
                        Text(
                            text = stringResource(R.string.owner_approval_reject_cta),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFCA5A5),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ManageRealVideosCard(
    videos: List<VideoItem>,
    onAddRealVideo: (title: String, artistOrHero: String, category: VideoCategory, videoUrl: String) -> Unit,
    onToggleVideoActive: (videoId: String, active: Boolean) -> Unit,
    onDeleteRealVideo: (String) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var artist by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(VideoCategory.GAANE) }
    var videoUrl by rememberSaveable { mutableStateOf("") }

    val selectableCategories = remember {
        VideoCategory.entries.filter { it != VideoCategory.ALL }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_manage_videos_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    tint = GoldHighlight,
                )
                Column {
                    Text(
                        text = stringResource(R.string.admin_manage_videos_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.admin_manage_videos_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Video ka Title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_video_title_input"),
                shape = RoundedCornerShape(14.dp),
            )

            OutlinedTextField(
                value = artist,
                onValueChange = { artist = it },
                label = { Text("Artist / Hero ka Naam") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_video_artist_input"),
                shape = RoundedCornerShape(14.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                selectableCategories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                        modifier = Modifier.testTag("admin_video_cat_${cat.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldBright,
                            selectedLabelColor = Color.Black,
                        ),
                    )
                }
            }

            OutlinedTextField(
                value = videoUrl,
                onValueChange = { videoUrl = it },
                label = { Text("Real Video Link (https://...)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_video_url_input"),
                shape = RoundedCornerShape(14.dp),
            )

            Button(
                onClick = {
                    val t = title.trim()
                    val a = artist.trim()
                    val u = videoUrl.trim()
                    if (t.isNotEmpty() && u.isNotEmpty()) {
                        onAddRealVideo(t, a, selectedCategory, u)
                        title = ""
                        artist = ""
                        videoUrl = ""
                    }
                },
                enabled = title.trim().isNotEmpty() && videoUrl.trim().isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_publish_video_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldBright,
                    contentColor = Color.Black,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            ) {
                Text(
                    text = "Video Live Karo",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                )
            }

            if (videos.isEmpty()) {
                Text(
                    text = "Abhi koi real video live nahi hai.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                videos.forEach { video ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_live_video_${video.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF141414),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = video.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                )
                                Text(
                                    text = "${video.category.label} • ${video.viewCount} Views • " +
                                        if (video.active) "CHALU" else "BAND",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (video.active) Color(0xFF86EFAC) else Color(0xFFFCA5A5),
                                )
                            }
                            Switch(
                                checked = video.active,
                                onCheckedChange = { checked -> onToggleVideoActive(video.id, checked) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.Black,
                                    checkedTrackColor = GoldBright,
                                ),
                                modifier = Modifier.testTag("admin_toggle_video_${video.id}"),
                            )
                            IconButton(
                                onClick = { onDeleteRealVideo(video.id) },
                                modifier = Modifier.testTag("admin_delete_video_${video.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Video Hatayein",
                                    tint = Color(0xFFF87171),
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
private fun ManageRealCompanyAdsCard(
    ads: List<RealCompanyAd>,
    onPublishCompanyAd: (
        companyName: String,
        tagline: String,
        contactOrUrl: String,
        planLabel: String,
        rewardCoinsPerView: Int,
        mediaUrl: String,
        placement: String,
        durationDays: Int,
    ) -> Unit,
    onToggleAdActive: (adId: String, active: Boolean) -> Unit,
    onDeleteCompanyAd: (String) -> Unit,
) {
    var companyName by rememberSaveable { mutableStateOf("") }
    var tagline by rememberSaveable { mutableStateOf("") }
    var contactOrUrl by rememberSaveable { mutableStateOf("") }
    var mediaUrl by rememberSaveable { mutableStateOf("") }
    var selectedDurationDays by rememberSaveable { mutableStateOf(1) }
    var selectedPlacement by rememberSaveable { mutableStateOf(com.example.model.AdPlacement.ALL) }
    var rewardCoinsText by rememberSaveable { mutableStateOf("20") }

    val durationOptions = listOf(
        Triple(1, "1 Din", "1 Din - ₹499"),
        Triple(7, "7 Din", "7 Din - ₹1999"),
        Triple(30, "30 Din", "30 Din - ₹4999"),
    )
    val nowMs = System.currentTimeMillis()
    val runningAds = ads.filter { it.isLiveAt(nowMs) }
    val stoppedOrExpiredAds = ads.filterNot { it.isLiveAt(nowMs) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_manage_ads_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = null,
                    tint = GoldHighlight,
                )
                Column {
                    Text(
                        text = stringResource(R.string.admin_manage_ads_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Naya Ad/Trailer/Video lagayein — din pure hone par apne aap band ho jayega.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = companyName,
                onValueChange = { companyName = it },
                label = { Text("Company ka Naam") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_ad_company_input"),
                shape = RoundedCornerShape(14.dp),
            )

            OutlinedTextField(
                value = tagline,
                onValueChange = { tagline = it },
                label = { Text("Ad / Trailer Message") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_ad_tagline_input"),
                shape = RoundedCornerShape(14.dp),
            )

            OutlinedTextField(
                value = mediaUrl,
                onValueChange = { mediaUrl = it },
                label = { Text("Video / Ad / Trailer Link (URL)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_ad_media_url_input"),
                shape = RoundedCornerShape(14.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = contactOrUrl,
                    onValueChange = { contactOrUrl = it },
                    label = { Text("Contact / Website") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("admin_ad_contact_input"),
                    shape = RoundedCornerShape(14.dp),
                )
                OutlinedTextField(
                    value = rewardCoinsText,
                    onValueChange = { input -> rewardCoinsText = input.filter(Char::isDigit).take(3) },
                    label = { Text("Coins/View") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_ad_coins_input"),
                    shape = RoundedCornerShape(14.dp),
                )
            }

            Text(
                text = "Kitne Din Chalega:",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = GoldHighlight,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                durationOptions.forEach { (days, chipLabel, _) ->
                    FilterChip(
                        selected = selectedDurationDays == days,
                        onClick = { selectedDurationDays = days },
                        label = { Text(chipLabel, fontWeight = FontWeight.Bold) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_ad_duration_${days}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldBright,
                            selectedLabelColor = Color.Black,
                            containerColor = Color(0xFF262626),
                            labelColor = Color.White,
                        ),
                    )
                }
            }

            Text(
                text = "Ad Kahan Dikhega:",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = GoldHighlight,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                com.example.model.AdPlacement.allOptions.forEach { (code, label) ->
                    FilterChip(
                        selected = selectedPlacement == code,
                        onClick = { selectedPlacement = code },
                        label = { Text(label, fontWeight = FontWeight.Bold, maxLines = 1) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_ad_placement_${code.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldBright,
                            selectedLabelColor = Color.Black,
                            containerColor = Color(0xFF262626),
                            labelColor = Color.White,
                        ),
                    )
                }
            }

            Button(
                onClick = {
                    val name = companyName.trim()
                    val msg = tagline.trim()
                    val contact = contactOrUrl.trim()
                    val plan = durationOptions.firstOrNull { it.first == selectedDurationDays }?.third ?: "1 Din - ₹499"
                    val coins = rewardCoinsText.toIntOrNull()?.coerceIn(0, 100) ?: 20
                    if (name.isNotEmpty() && msg.isNotEmpty()) {
                        onPublishCompanyAd(name, msg, contact, plan, coins, mediaUrl.trim(), selectedPlacement, selectedDurationDays)
                        companyName = ""
                        tagline = ""
                        contactOrUrl = ""
                        mediaUrl = ""
                    }
                },
                enabled = companyName.trim().isNotEmpty() && tagline.trim().isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_publish_ad_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldBright,
                    contentColor = Color.Black,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            ) {
                Text(
                    text = "Ad Live Karo ($selectedDurationDays Din)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                )
            }

            // Running (CHALU) list
            Text(
                text = "CHALU Ads (${runningAds.size})",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = Color(0xFF86EFAC),
                modifier = Modifier.testTag("admin_running_ads_header"),
            )
            if (runningAds.isEmpty()) {
                Text(
                    text = "Abhi koi Ad live nahi chal raha hai.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                runningAds.forEach { ad ->
                    AdminAdRow(
                        ad = ad,
                        nowMs = nowMs,
                        onToggleAdActive = onToggleAdActive,
                        onDeleteCompanyAd = onDeleteCompanyAd,
                    )
                }
            }

            // Stopped / Expired (BAND) list
            Text(
                text = "BAND / EXPIRED Ads (${stoppedOrExpiredAds.size})",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = Color(0xFFFCA5A5),
                modifier = Modifier.testTag("admin_stopped_ads_header"),
            )
            if (stoppedOrExpiredAds.isEmpty()) {
                Text(
                    text = "Abhi koi band ya expired Ad nahi hai.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                stoppedOrExpiredAds.forEach { ad ->
                    AdminAdRow(
                        ad = ad,
                        nowMs = nowMs,
                        onToggleAdActive = onToggleAdActive,
                        onDeleteCompanyAd = onDeleteCompanyAd,
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminAdRow(
    ad: RealCompanyAd,
    nowMs: Long,
    onToggleAdActive: (adId: String, active: Boolean) -> Unit,
    onDeleteCompanyAd: (String) -> Unit,
) {
    val isExpired = ad.isExpiredAt(nowMs)
    val isLive = ad.isLiveAt(nowMs)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_live_ad_${ad.id}"),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF141414),
        border = BorderStroke(
            1.dp,
            when {
                isLive -> GoldBright
                isExpired -> Color(0xFFEF4444)
                else -> MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = ad.companyName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                )
                Text(
                    text = "${com.example.model.AdPlacement.labelFor(ad.placement)} • ${ad.durationDays} Din • +${ad.rewardCoinsPerView}c",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldHighlight,
                )
                Text(
                    text = when {
                        isExpired -> "EXPIRED — Auto Band"
                        isLive -> "CHALU • ${ad.remainingDurationLabel(nowMs)}"
                        else -> "BAND (Owner dwara roka gaya)"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = when {
                        isLive -> Color(0xFF86EFAC)
                        isExpired -> Color(0xFFFCA5A5)
                        else -> Color(0xFFFDE68A)
                    },
                )
            }
            Switch(
                checked = ad.active && !isExpired,
                enabled = !isExpired,
                onCheckedChange = { checked -> onToggleAdActive(ad.id, checked) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = GoldBright,
                ),
                modifier = Modifier.testTag("admin_toggle_ad_${ad.id}"),
            )
            IconButton(
                onClick = { onDeleteCompanyAd(ad.id) },
                modifier = Modifier.testTag("admin_delete_ad_${ad.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Ad Hatayein",
                    tint = Color(0xFFF87171),
                )
            }
        }
    }
}

@Composable
private fun ManageAdMobIdsCard(
    bannerId: String,
    interstitialId: String,
    rewardedId: String,
    onSave: (bannerId: String, interstitialId: String, rewardedId: String) -> Unit,
) {
    var bannerDraft by rememberSaveable(bannerId) { mutableStateOf(bannerId) }
    var interstitialDraft by rememberSaveable(interstitialId) { mutableStateOf(interstitialId) }
    var rewardedDraft by rememberSaveable(rewardedId) { mutableStateOf(rewardedId) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_admob_ids_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, Color(0xFF3B82F6)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Google AdMob Ad Unit IDs",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
            )
            Text(
                text = "Asli Google AdMob Banner, Interstitial aur Rewarded Ad Unit IDs set hain. Zaroorat padne par yahan se update karke Save kar sakte hain.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFD1D5DB),
            )
            OutlinedTextField(
                value = bannerDraft,
                onValueChange = { bannerDraft = it },
                label = { Text("Banner Ad ID") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_admob_banner_input"),
                shape = RoundedCornerShape(14.dp),
            )
            OutlinedTextField(
                value = interstitialDraft,
                onValueChange = { interstitialDraft = it },
                label = { Text("Interstitial Ad ID") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_admob_interstitial_input"),
                shape = RoundedCornerShape(14.dp),
            )
            OutlinedTextField(
                value = rewardedDraft,
                onValueChange = { rewardedDraft = it },
                label = { Text("Rewarded Ad ID") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_admob_rewarded_input"),
                shape = RoundedCornerShape(14.dp),
            )
            Button(
                onClick = { onSave(bannerDraft, interstitialDraft, rewardedDraft) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_save_admob_ids_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF3B82F6),
                    contentColor = Color.White,
                ),
            ) {
                Text(
                    text = "AdMob IDs Save Karo",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                )
            }
        }
    }
}

@Composable
private fun Malik7030BreakdownSection(
    adminState: AdminState,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_70_30_hisab_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Pura Kamai Hisab (Automatic • Read-Only)",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = GoldHighlight,
        )

        // 1. Company Ad se Aaya
        Malik7030SplitCard(
            title = "1. Company Ad se Aaya",
            totalRupees = adminState.companyAdGrossRupees,
            malik70Rupees = adminState.companyAdMalik70Rupees,
            customer30Rupees = adminState.companyAdCustomer30Rupees,
            modifier = Modifier.testTag("admin_hisab_company_ad_card"),
        )

        // 2. Video se Aaya
        Malik7030SplitCard(
            title = "2. Video se Aaya",
            totalRupees = adminState.videoGrossRupees,
            malik70Rupees = adminState.videoMalik70Rupees,
            customer30Rupees = adminState.videoCustomer30Rupees,
            modifier = Modifier.testTag("admin_hisab_video_card"),
        )

        // 3. Total Meri Kamai
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_hisab_total_malik70_card"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1F1600)),
            border = BorderStroke(2.dp, GoldBright),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "3. Total Owner Kamai",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = GoldHighlight,
                    )
                    Text(
                        text = "Company Ad + Video • Apne aap calculate hota hai",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFE5E7EB),
                    )
                }
                Text(
                    text = "₹${adminState.totalMalik70KamaiRupees}",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = GoldBright,
                )
            }
        }
    }
}

@Composable
private fun Malik7030SplitCard(
    title: String,
    totalRupees: Int,
    malik70Rupees: Int,
    customer30Rupees: Int,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
        border = BorderStroke(1.5.dp, Color(0xFF3F3F46)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HisabMetricBox(
                    label = "Total",
                    value = "₹$totalRupees",
                    accentColor = Color.White,
                    containerColor = Color(0xFF1F1F1F),
                    modifier = Modifier.weight(1f),
                )
                HisabMetricBox(
                    label = "Mera Hissa",
                    value = "₹$malik70Rupees",
                    accentColor = GoldHighlight,
                    containerColor = Color(0xFF2B2000),
                    modifier = Modifier.weight(1f),
                )
                HisabMetricBox(
                    label = "Customer Coins",
                    value = "₹$customer30Rupees",
                    accentColor = Color(0xFF86EFAC),
                    containerColor = Color(0xFF0D2818),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun HisabMetricBox(
    label: String,
    value: String,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFD1D5DB),
            maxLines = 1,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = accentColor,
            maxLines = 1,
        )
    }
}
