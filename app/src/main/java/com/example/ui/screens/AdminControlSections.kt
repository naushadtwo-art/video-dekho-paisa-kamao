package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ShareAndInstallHelper
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.model.AdPlacement
import com.example.model.AdSubmissionItem
import com.example.model.ManagedUserRecord
import com.example.model.SubmissionStatus
import com.example.model.VideoSubmissionItem
import com.example.model.extractAdDaysLabel
import com.example.model.extractAdPriceLabel
import com.example.model.maskUpiId
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight

@Composable
fun MalikSummaryBadgesRow(
    pendingVideos: Int,
    pendingAds: Int,
    todayEarningRupees: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SummaryBadgeBox(
            label = "Pending Videos",
            value = pendingVideos.toString(),
            highlight = pendingVideos > 0,
            modifier = Modifier
                .weight(1f)
                .testTag("malik_summary_pending_videos"),
        )
        SummaryBadgeBox(
            label = "Pending Ads",
            value = pendingAds.toString(),
            highlight = pendingAds > 0,
            modifier = Modifier
                .weight(1f)
                .testTag("malik_summary_pending_ads"),
        )
        SummaryBadgeBox(
            label = "Aaj Kamai",
            value = "₹$todayEarningRupees",
            highlight = true,
            modifier = Modifier
                .weight(1f)
                .testTag("malik_summary_today_earning"),
        )
    }
}

@Composable
private fun SummaryBadgeBox(
    label: String,
    value: String,
    highlight: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (highlight) Color(0xFF2B2100) else Color(0xFF141414),
        border = BorderStroke(1.5.dp, if (highlight) GoldBright else Color(0xFF3F3F46)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                ),
                color = if (highlight) GoldHighlight else Color.White,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color(0xFFD1D5DB),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun PendingVideosQueueCard(
    submissions: List<VideoSubmissionItem>,
    onReview: (VideoSubmissionItem, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val pendingCount = submissions.count { it.status == SubmissionStatus.PENDING }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_pending_videos_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, if (pendingCount > 0) GoldBright else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VideoLibrary,
                        contentDescription = null,
                        tint = GoldHighlight,
                    )
                    Text(
                        text = "Pending Videos ($pendingCount)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                    )
                }
                Text(
                    text = "Approve / Reject",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldHighlight,
                )
            }

            if (submissions.isEmpty()) {
                Text(
                    text = "Abhi koi Video submission pending nahi hai.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                submissions.forEach { item ->
                    val isPending = item.status == SubmissionStatus.PENDING
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pending_video_item_${item.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF141414),
                        border = BorderStroke(1.dp, if (isPending) GoldBright else Color(0xFF3F3F46)),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${item.submitterName} • ${item.submitterPhone} • ${item.category.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFD1D5DB),
                                    )
                                    if (item.videoUrl.isNotBlank()) {
                                        Text(
                                            text = item.videoUrl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldHighlight,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    } else {
                                        Text(
                                            text = "WhatsApp pe video bheja gaya hai",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF86EFAC),
                                        )
                                    }
                                }
                                StatusPill(status = item.status)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (isPending) {
                                    Button(
                                        onClick = { onReview(item, true) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("approve_video_${item.id}"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = GoldBright,
                                            contentColor = Color.Black,
                                        ),
                                    ) {
                                        Text(
                                            text = "YES - Live",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            maxLines = 1,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onReview(item, false) },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("reject_video_${item.id}"),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color(0xFFF87171)),
                                    ) {
                                        Text(
                                            text = "Reject",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFFFCA5A5),
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        ShareAndInstallHelper.openWhatsAppChat(
                                            context = context,
                                            phone10Digits = item.submitterPhone.filter(Char::isDigit).takeLast(10)
                                                .ifBlank { ShareAndInstallHelper.OWNER_CONTACT_NUMBER },
                                            message = "Namaste ${item.submitterName}, aapki video '${item.title}' ke baare me baat karni thi.",
                                        )
                                    },
                                    modifier = Modifier.height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFF25D366)),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Chat,
                                        contentDescription = "WhatsApp",
                                        tint = Color(0xFF4ADE80),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PendingAdsQueueCard(
    submissions: List<AdSubmissionItem>,
    onApproveForPayment: (AdSubmissionItem) -> Unit = {},
    onReview: (AdSubmissionItem, Boolean, String, String) -> Unit,
    onMarkFakeUtrAd: (AdSubmissionItem) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val pendingCount = submissions.count {
        it.status == SubmissionStatus.PENDING_REVIEW ||
            it.status == SubmissionStatus.PENDING ||
            it.status == SubmissionStatus.PAYMENT_SUBMITTED
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_pending_ads_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, if (pendingCount > 0) GoldBright else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = GoldHighlight,
                    )
                    Text(
                        text = "Ad Requests ($pendingCount Action)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                    )
                }
                Text(
                    text = "2-Step Check",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldHighlight,
                )
            }

            if (submissions.isEmpty()) {
                Text(
                    text = "Abhi koi Company Ad request pending nahi hai.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                submissions.forEach { item ->
                    val needsContentCheck = item.status == SubmissionStatus.PENDING_REVIEW ||
                        item.status == SubmissionStatus.PENDING
                    val awaitingPayment = item.status == SubmissionStatus.AWAITING_PAYMENT
                    val needsPaymentCheck = item.status == SubmissionStatus.PAYMENT_SUBMITTED

                    var chosenPlacement by rememberSaveable(item.id) { mutableStateOf(AdPlacement.ALL) }
                    var mediaUrlDraft by rememberSaveable(item.id) { mutableStateOf("") }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pending_ad_item_${item.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF141414),
                        border = BorderStroke(
                            1.dp,
                            when {
                                needsContentCheck || needsPaymentCheck -> GoldBright
                                awaitingPayment -> Color(0xFF25D366)
                                else -> Color(0xFF3F3F46)
                            },
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = item.companyName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (item.submitterName.isNotBlank()) {
                                        Text(
                                            text = "Naam: ${item.submitterName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFD1D5DB),
                                        )
                                    }
                                    Text(
                                        text = "Mobile: ${item.contactNumber} • ${item.planLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GoldHighlight,
                                    )
                                    if (item.adType.isNotBlank() || item.tagline.isNotBlank()) {
                                        Text(
                                            text = "Vishay: ${item.adType.ifBlank { item.tagline }}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White,
                                        )
                                    }
                                    if (item.messageText.isNotBlank()) {
                                        Text(
                                            text = "Message: ${item.messageText}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFD1D5DB),
                                        )
                                    }
                                    if (item.utrNumber.isNotBlank()) {
                                        Surface(
                                            color = Color(0xFF1F1600),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.6f)),
                                            modifier = Modifier.padding(top = 2.dp),
                                        ) {
                                            Text(
                                                text = "UTR: ${item.utrNumber}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = GoldHighlight,
                                                modifier = Modifier
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                                    .testTag("pending_ad_utr_${item.id}"),
                                            )
                                        }
                                    }
                                    if (item.mediaSummary.isNotBlank()) {
                                        Text(
                                            text = "Media: ${item.mediaSummary}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color(0xFF86EFAC),
                                        )
                                    }
                                }
                                StatusPill(status = item.status)
                            }

                            when {
                                needsContentCheck -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onApproveForPayment(item) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("approve_content_unlock_payment_${item.id}"),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF25D366),
                                                contentColor = Color.Black,
                                            ),
                                        ) {
                                            Text(
                                                text = "Check OK — Payment Kholo",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                maxLines = 1,
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            OutlinedButton(
                                                onClick = { onReview(item, false, AdPlacement.ALL, "") },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("reject_ad_${item.id}"),
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, Color(0xFFF87171)),
                                            ) {
                                                Text(
                                                    text = "Cancel (No Payment)",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color(0xFFFCA5A5),
                                                    maxLines = 1,
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    ShareAndInstallHelper.openWhatsAppChat(
                                                        context = context,
                                                        phone10Digits = item.contactNumber.filter(Char::isDigit).takeLast(10)
                                                            .ifBlank { ShareAndInstallHelper.OWNER_CONTACT_NUMBER },
                                                        message = "Namaste ${item.companyName}, aapke Ad/Video review ke baare me baat karni thi.",
                                                    )
                                                },
                                                modifier = Modifier.height(48.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, Color(0xFF25D366)),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Chat,
                                                    contentDescription = "WhatsApp",
                                                    tint = Color(0xFF4ADE80),
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                awaitingPayment -> {
                                    Text(
                                        text = "Payment khula hai — User ke payment & UTR ka intezaar hai.",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF86EFAC),
                                    )
                                }

                                needsPaymentCheck -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "Ad Kahan Dikhega:",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = GoldHighlight,
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            AdPlacement.allOptions.forEach { (code, label) ->
                                                FilterChip(
                                                    selected = chosenPlacement == code,
                                                    onClick = { chosenPlacement = code },
                                                    label = { Text(label, maxLines = 1) },
                                                    modifier = Modifier.height(48.dp),
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = GoldBright,
                                                        selectedLabelColor = Color.Black,
                                                        containerColor = Color(0xFF262626),
                                                        labelColor = Color.White,
                                                    ),
                                                )
                                            }
                                        }
                                        OutlinedTextField(
                                            value = mediaUrlDraft,
                                            onValueChange = { mediaUrlDraft = it },
                                            label = { Text("Video/Ad Link (Optional)") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        Button(
                                            onClick = { onReview(item, true, chosenPlacement, mediaUrlDraft.trim()) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("approve_ad_${item.id}"),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF25D366),
                                                contentColor = Color.Black,
                                            ),
                                        ) {
                                            Text(
                                                text = "FINAL APPROVE — Ad Chalao",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                maxLines = 1,
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            OutlinedButton(
                                                onClick = { onReview(item, false, AdPlacement.ALL, "") },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("reject_ad_${item.id}"),
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, Color(0xFFF87171)),
                                            ) {
                                                Text(
                                                    text = "Reject",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color(0xFFFCA5A5),
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = { onMarkFakeUtrAd(item) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("fake_utr_ad_${item.id}"),
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, Color(0xFFEF4444)),
                                            ) {
                                                Text(
                                                    text = "Fake UTR Block",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color(0xFFFCA5A5),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (!needsContentCheck) {
                                OutlinedButton(
                                    onClick = {
                                        ShareAndInstallHelper.openWhatsAppChat(
                                            context = context,
                                            phone10Digits = item.contactNumber.filter(Char::isDigit).takeLast(10)
                                                .ifBlank { ShareAndInstallHelper.OWNER_CONTACT_NUMBER },
                                            message = "Namaste ${item.companyName}, aapke Ad (${item.planLabel}) ke baare me baat karni thi.",
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFF25D366)),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Chat,
                                        contentDescription = "WhatsApp",
                                        tint = Color(0xFF4ADE80),
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = "WhatsApp Chat",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF86EFAC),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ManageUsersControlCard(
    users: List<ManagedUserRecord>,
    onToggleUserBlocked: (userId: String, blocked: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_manage_users_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SupervisorAccount,
                    contentDescription = null,
                    tint = GoldHighlight,
                )
                Column {
                    Text(
                        text = "Users Control (${users.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                    )
                    Text(
                        text = "Kisi bhi fake ya fraud user ko Block / Unblock karein",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (users.isEmpty()) {
                Text(
                    text = "Abhi koi signed-in user record nahi mila (Verified Owner login se list dikhegi).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                users.forEach { user ->
                    val shortUid = if (user.userId.length > 10) "${user.userId.take(10)}…" else user.userId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_user_row_${user.userId}"),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF141414),
                        border = BorderStroke(
                            1.dp,
                            if (user.blocked) Color(0xFFF87171) else Color(0xFF3F3F46),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "ID: $shortUid",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                    Surface(
                                        color = if (user.blocked) Color(0xFF450A0A) else Color(0xFF0F2E1A),
                                        shape = RoundedCornerShape(50),
                                    ) {
                                        Text(
                                            text = if (user.blocked) "BLOCKED" else "ACTIVE",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 10.sp,
                                            ),
                                            color = if (user.blocked) Color(0xFFFCA5A5) else Color(0xFF86EFAC),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "${user.userCoins}c • ${user.videosWatchedCount}V / ${user.adsWatchedCount}A",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GoldHighlight,
                                )
                                if (user.userUpiId.isNotBlank()) {
                                    Text(
                                        text = "UPI: ${maskUpiId(user.userUpiId)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFD1D5DB),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            if (user.blocked) {
                                Button(
                                    onClick = { onToggleUserBlocked(user.userId, false) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("admin_unblock_user_${user.userId}"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF25D366),
                                        contentColor = Color.Black,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(
                                        text = "Unblock",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onToggleUserBlocked(user.userId, true) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("admin_block_user_${user.userId}"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFFF87171)),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Block,
                                        contentDescription = null,
                                        tint = Color(0xFFFCA5A5),
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(
                                        text = "Block",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFFCA5A5),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(status: String) {
    val (bg, fg, label) = when (status) {
        SubmissionStatus.APPROVED -> Triple(Color(0xFF0F2E1A), Color(0xFF86EFAC), "LIVE")
        SubmissionStatus.AWAITING_PAYMENT -> Triple(Color(0xFF0F2E1A), Color(0xFF86EFAC), "PAYMENT KHULA")
        SubmissionStatus.PAYMENT_SUBMITTED -> Triple(Color(0xFF2B2100), GoldHighlight, "UTR CHECK")
        SubmissionStatus.BLOCKED_FAKE_UTR -> Triple(Color(0xFF7F1D1D), Color(0xFFFECACA), "FAKE UTR BLOCKED")
        SubmissionStatus.REJECTED -> Triple(Color(0xFF450A0A), Color(0xFFFCA5A5), "CANCELLED")
        SubmissionStatus.PENDING_REVIEW,
        SubmissionStatus.PENDING,
        -> Triple(Color(0xFF2B2100), GoldHighlight, "CHECK PENDING")
        else -> Triple(Color(0xFF2B2100), GoldHighlight, "CHECK PENDING")
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp,
            ),
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

/**
 * Dedicated City Dost-style Malik Payment Approval screen ("NAYE PAYMENT CHECK KARO").
 * Supports the 2-step flow: content check (Check OK -> unlock payment / Cancel) and
 * final payment/UTR verification (Final Approve / Reject / Fake UTR Block).
 */
@Composable
fun AdminPaymentApprovalPage(
    submissions: List<AdSubmissionItem>,
    onBack: () -> Unit,
    onApproveForPayment: (AdSubmissionItem) -> Unit = {},
    onApprove: (AdSubmissionItem, String, String) -> Unit,
    onReject: (AdSubmissionItem) -> Unit,
    onMarkFakeUtrAd: (AdSubmissionItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val sortedSubmissions = submissions.sortedBy {
        when (it.status) {
            SubmissionStatus.PAYMENT_SUBMITTED -> 0
            SubmissionStatus.PENDING_REVIEW, SubmissionStatus.PENDING -> 1
            SubmissionStatus.AWAITING_PAYMENT -> 2
            else -> 3
        }
    }
    val pendingCount = submissions.count {
        it.status == SubmissionStatus.PENDING_REVIEW ||
            it.status == SubmissionStatus.PENDING ||
            it.status == SubmissionStatus.PAYMENT_SUBMITTED
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("admin_payment_approval_page"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF141414))
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("payment_approval_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = Color.White,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.admin_payment_check_cta),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = GoldHighlight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$pendingCount Pending Ad Payment • Approve ke baad hi Ad chalega",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFD1D5DB),
                )
            }
            Surface(
                color = if (pendingCount > 0) GoldBright else Color(0xFF262626),
                shape = RoundedCornerShape(50),
            ) {
                Text(
                    text = "$pendingCount Pending",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (pendingCount > 0) Color.Black else Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .testTag("payment_approval_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (sortedSubmissions.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
                            border = BorderStroke(1.dp, Color(0xFF3F3F46)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Payments,
                                    contentDescription = null,
                                    tint = GoldHighlight,
                                    modifier = Modifier.size(36.dp),
                                )
                                Text(
                                    text = "Abhi koi naya Ad Payment pending nahi hai.",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                                Text(
                                    text = "Jab koi naya Ad review ya payment/UTR check ke liye aayega, wo yaha dikhega.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD1D5DB),
                                )
                            }
                        }
                    }
                } else {
                    items(sortedSubmissions, key = { "pay_check_${it.id}" }) { item ->
                        val needsContentCheck = item.status == SubmissionStatus.PENDING_REVIEW ||
                            item.status == SubmissionStatus.PENDING
                        val needsPaymentCheck = item.status == SubmissionStatus.PAYMENT_SUBMITTED
                        val isPending = needsContentCheck || needsPaymentCheck
                        val daysLabel = extractAdDaysLabel(item.planLabel)
                        val priceLabel = extractAdPriceLabel(item.planLabel)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("payment_approval_card_${item.id}"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
                            border = BorderStroke(1.5.dp, if (isPending) GoldBright else Color(0xFF3F3F46)),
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
                                    Text(
                                        text = item.companyName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    StatusPill(status = item.status)
                                }

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF1B1B1B),
                                    border = BorderStroke(1.dp, Color(0xFF2E2E2E)),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (item.submitterName.isNotBlank()) {
                                            PaymentDetailRow("Naam", item.submitterName)
                                        }
                                        PaymentDetailRow("Company ka Naam", item.companyName)
                                        PaymentDetailRow("Mobile Number", item.contactNumber)
                                        if (item.adType.isNotBlank()) {
                                            PaymentDetailRow("Vishay", item.adType)
                                        }
                                        PaymentDetailRow("Kitne Din ka Ad", daysLabel)
                                        PaymentDetailRow("Kitna Paisa", priceLabel, highlight = true)
                                        PaymentDetailRow(
                                            "Transaction ID / UTR",
                                            item.utrNumber.ifBlank { "Abhi payment pending" },
                                            highlight = item.utrNumber.isNotBlank(),
                                        )
                                        PaymentDetailRow(
                                            "Ad ki Photo / Video",
                                            item.mediaSummary.ifBlank { "WhatsApp par check karein" },
                                        )
                                    }
                                }

                                if (needsContentCheck) {
                                    Button(
                                        onClick = { onApproveForPayment(item) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("payment_unlock_${item.id}"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF25D366),
                                            contentColor = Color.Black,
                                        ),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color.Black,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(
                                            text = "Check OK — Payment Kholo",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onReject(item) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("payment_reject_${item.id}"),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.5.dp, Color(0xFFF87171)),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = null,
                                            tint = Color(0xFFFCA5A5),
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(
                                            text = "Cancel (No Payment)",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color(0xFFFCA5A5),
                                        )
                                    }
                                } else if (needsPaymentCheck) {
                                    Button(
                                        onClick = { onApprove(item, AdPlacement.ALL, "") },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("payment_approve_${item.id}"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF25D366),
                                            contentColor = Color.Black,
                                        ),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color.Black,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(
                                            text = "FINAL APPROVE — Ad Chalao",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { onReject(item) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("payment_reject_${item.id}"),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.5.dp, Color(0xFFF87171)),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = null,
                                            tint = Color(0xFFFCA5A5),
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(
                                            text = stringResource(R.string.admin_payment_reject_cta),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color(0xFFFCA5A5),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { onMarkFakeUtrAd(item) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("payment_fake_utr_${item.id}"),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, Color(0xFFEF4444)),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Block,
                                            contentDescription = null,
                                            tint = Color(0xFFFCA5A5),
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(
                                            text = stringResource(R.string.ad_fake_utr_cta),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color(0xFFFCA5A5),
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        ShareAndInstallHelper.openWhatsAppChat(
                                            context = context,
                                            phone10Digits = item.contactNumber.filter(Char::isDigit).takeLast(10)
                                                .ifBlank { ShareAndInstallHelper.OWNER_CONTACT_NUMBER },
                                            message = "Namaste ${item.companyName}, aapke Ad (${item.planLabel}, UTR: ${item.utrNumber}) payment verification ke baare me message hai.",
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Color(0xFF25D366)),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Chat,
                                        contentDescription = "WhatsApp par Photo/Video dekhein",
                                        tint = Color(0xFF4ADE80),
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = "WhatsApp Par Photo / Video Dekhein",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF86EFAC),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentDetailRow(
    label: String,
    value: String,
    highlight: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFF9CA3AF),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (highlight) FontWeight.ExtraBold else FontWeight.Bold,
            ),
            color = if (highlight) GoldHighlight else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
