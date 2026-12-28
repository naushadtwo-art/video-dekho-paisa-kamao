package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ShareAndInstallHelper
import com.example.model.AdSubmissionItem
import com.example.model.SubmissionStatus
import com.example.model.isPlausibleRealUtr
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight

data class AdRateOption(
    val label: String,
    val shortTitle: String,
    val amountRupees: Int,
)

val STANDARD_AD_RATE_OPTIONS: List<AdRateOption> = listOf(
    AdRateOption(label = "1 Din - ₹499", shortTitle = "1 Din ₹499", amountRupees = 499),
    AdRateOption(label = "7 Din - ₹1999", shortTitle = "7 Din ₹1999", amountRupees = 1999),
    AdRateOption(label = "30 Din - ₹4999", shortTitle = "30 Din ₹4999", amountRupees = 4999),
)

/**
 * Safety & anti-scam rules box displayed in BOTH ad/video submission forms.
 */
@Composable
fun AdSafetyNoticeBox(
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color(0xFF241A08),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ad_safety_notice_box"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = GoldHighlight,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.ad_safety_heading),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = GoldHighlight,
                )
            }
            Text(
                text = "• ${stringResource(R.string.ad_safety_rule_illegal)}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color(0xFFFDE68A),
            )
            Text(
                text = "• ${stringResource(R.string.ad_safety_rule_fake_utr)}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color(0xFFFDE68A),
            )
            Text(
                text = "• ${stringResource(R.string.ad_safety_rule_process)}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color(0xFF86EFAC),
            )
        }
    }
}

/**
 * Step 3–5 status & gated payment section shared across BOTH ad/video submission forms.
 * Strictly hides QR Code, UPI ID, and UTR field until the Owner sets status == AWAITING_PAYMENT.
 */
@Composable
fun AdSubmissionStatusAndPaymentSection(
    submissions: List<AdSubmissionItem>,
    onSubmitPaymentUtr: (submissionId: String, companyName: String, planLabel: String, utrNumber: String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (submissions.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ad_submission_status_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.ad_status_section_title),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = GoldHighlight,
        )

        submissions.take(5).forEach { sub ->
            AdSubmissionSingleStepCard(
                sub = sub,
                onSubmitPaymentUtr = onSubmitPaymentUtr,
                onShowMessage = onShowMessage,
            )
        }
    }
}

@Composable
private fun AdSubmissionSingleStepCard(
    sub: AdSubmissionItem,
    onSubmitPaymentUtr: (submissionId: String, companyName: String, planLabel: String, utrNumber: String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val status = sub.status
    val isAwaitingPayment = status == SubmissionStatus.AWAITING_PAYMENT
    val isPaymentSubmitted = status == SubmissionStatus.PAYMENT_SUBMITTED
    val isApproved = status == SubmissionStatus.APPROVED
    val isRejected = status == SubmissionStatus.REJECTED
    val isBlocked = status == SubmissionStatus.BLOCKED_FAKE_UTR

    val bgColor = when {
        isApproved -> Color(0xFF0F2E1A)
        isAwaitingPayment -> Color(0xFF132218)
        isRejected || isBlocked -> Color(0xFF3B0D0D)
        isPaymentSubmitted -> Color(0xFF0F1E33)
        else -> Color(0xFF241B05)
    }
    val borderColor = when {
        isApproved -> Color(0xFF4ADE80)
        isAwaitingPayment -> Color(0xFF25D366)
        isRejected || isBlocked -> Color(0xFFF87171)
        isPaymentSubmitted -> Color(0xFF60A5FA)
        else -> GoldBright
    }
    val titleColor = when {
        isApproved || isAwaitingPayment -> Color(0xFF86EFAC)
        isRejected || isBlocked -> Color(0xFFFCA5A5)
        isPaymentSubmitted -> Color(0xFF93C5FD)
        else -> GoldHighlight
    }
    val icon = when {
        isApproved -> Icons.Rounded.Verified
        isAwaitingPayment -> Icons.Rounded.CheckCircle
        isRejected || isBlocked -> Icons.Rounded.Block
        else -> Icons.Rounded.HourglassTop
    }
    val statusHeadline = when (status) {
        SubmissionStatus.AWAITING_PAYMENT -> stringResource(R.string.ad_status_awaiting_payment)
        SubmissionStatus.PAYMENT_SUBMITTED -> stringResource(R.string.ad_status_payment_submitted)
        SubmissionStatus.APPROVED -> stringResource(R.string.ad_status_approved)
        SubmissionStatus.REJECTED -> stringResource(R.string.ad_status_rejected)
        SubmissionStatus.BLOCKED_FAKE_UTR -> stringResource(R.string.ad_status_blocked_fake_utr)
        else -> stringResource(R.string.ad_status_pending_review)
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ad_status_card_${sub.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = titleColor,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = statusHeadline,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = titleColor,
                )
            }

            Text(
                text = buildString {
                    append(sub.companyName)
                    if (sub.adType.isNotBlank()) append(" • ${sub.adType}")
                    else if (sub.tagline.isNotBlank()) append(" • ${sub.tagline}")
                },
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
            )

            if (sub.mediaSummary.isNotBlank()) {
                Text(
                    text = "Media: ${sub.mediaSummary}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFD1D5DB),
                )
            }

            if (sub.utrNumber.isNotBlank()) {
                Text(
                    text = "UTR: ${sub.utrNumber} (${sub.planLabel})",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFE5E7EB),
                )
            }

            // ONLY unlock Plan Selection, QR Code, UPI ID, and UTR input AFTER Owner approves content!
            if (isAwaitingPayment) {
                var selectedRateIndex by rememberSaveable(sub.id) { mutableStateOf(1) }
                var utrInput by rememberSaveable(sub.id) { mutableStateOf("") }
                var utrError by rememberSaveable(sub.id) { mutableStateOf<String?>(null) }

                val selectedRate = STANDARD_AD_RATE_OPTIONS.getOrElse(selectedRateIndex) { STANDARD_AD_RATE_OPTIONS[1] }

                Text(
                    text = "Plan Chunein (Rate):",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = GoldHighlight,
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        STANDARD_AD_RATE_OPTIONS.forEachIndexed { idx, opt ->
                            FilterChip(
                                selected = selectedRateIndex == idx,
                                onClick = { selectedRateIndex = idx },
                                label = {
                                    Text(
                                        text = opt.shortTitle,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("unlocked_plan_chip_${sub.id}_${opt.amountRupees}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldBright,
                                    selectedLabelColor = Color.Black,
                                    containerColor = Color(0xFF1F2937),
                                    labelColor = Color.White,
                                ),
                            )
                        }
                    }
                }

                UpiQrPaymentCard(
                    amountRupees = selectedRate.amountRupees,
                    planLabel = selectedRate.label,
                    onShowMessage = onShowMessage,
                )

                OutlinedTextField(
                    value = utrInput,
                    onValueChange = { raw ->
                        utrInput = raw.uppercase().filter { it.isLetterOrDigit() }.take(24)
                        utrError = null
                    },
                    label = { Text(stringResource(R.string.brand_contact_field_utr)) },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.ad_utr_hint),
                            color = Color(0xFF9CA3AF),
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF0A0A0A),
                        unfocusedContainerColor = Color(0xFF0A0A0A),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = GoldBright,
                        unfocusedBorderColor = Color(0xFF3F3F46),
                        focusedLabelColor = GoldHighlight,
                        unfocusedLabelColor = Color(0xFF9CA3AF),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unlocked_utr_input_${sub.id}"),
                )

                if (!utrError.isNullOrBlank()) {
                    Text(
                        text = utrError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFFCA5A5),
                    )
                }

                Button(
                    onClick = {
                        val cleanUtr = utrInput.trim().uppercase()
                        if (cleanUtr.length < 12 || !isPlausibleRealUtr(cleanUtr)) {
                            utrError = "Sahi 12-number UTR dalein! Galat ya jhootha UTR dala to ad nahi chalega."
                        } else {
                            utrError = null
                            onSubmitPaymentUtr(sub.id, sub.companyName, selectedRate.label, cleanUtr)
                            ShareAndInstallHelper.sendAdPaymentUtrWhatsApp(
                                context = context,
                                name = sub.submitterName,
                                mobileNumber = sub.contactNumber,
                                companyName = sub.companyName,
                                adType = sub.adType.ifBlank { sub.tagline },
                                planLabel = selectedRate.label,
                                utrNumber = cleanUtr,
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("unlocked_payment_submit_button_${sub.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF25D366),
                        contentColor = Color.Black,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Chat,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Payment & UTR Bhejo",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }
            }
        }
    }
}
