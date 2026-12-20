package com.example.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.QrCode2
import com.example.R
import com.example.data.ShareAndInstallHelper
import com.example.model.AdOwnerType
import com.example.model.AdSubmissionItem
import com.example.model.SubmissionStatus
import com.example.model.isPlausibleRealUtr
import com.example.ui.components.MalikContactBar
import com.example.ui.components.RevenueSplitBanner
import com.example.ui.components.UpiQrPaymentCard
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class AdPlan(val label: String, val priceText: String, val amountRupees: Int) {
    ONE_DAY("1 Din - ₹499", "₹499", 499),
    SEVEN_DAYS("7 Din - ₹1999", "₹1999", 1999),
    THIRTY_DAYS("30 Din - ₹4999", "₹4999", 4999),
}

@Composable
fun CompanyAdScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    initialAdOwnerType: AdOwnerType = AdOwnerType.SELF,
    myAdSubmissions: List<AdSubmissionItem> = emptyList(),
    onSubmitAdToServer: (
        companyName: String,
        contactNumber: String,
        planLabel: String,
        tagline: String,
        utrNumber: String,
        mediaSummary: String,
    ) -> Unit = { _, _, _, _, _, _ -> },
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current

    var selectedOwnerType by rememberSaveable(initialAdOwnerType) { mutableStateOf(initialAdOwnerType) }
    var selectedPlan by rememberSaveable { mutableStateOf(AdPlan.SEVEN_DAYS) }
    var companyName by rememberSaveable { mutableStateOf("") }
    var contactNumber by rememberSaveable { mutableStateOf("") }
    var utrNumber by rememberSaveable { mutableStateOf("") }
    var formError by rememberSaveable { mutableStateOf<String?>(null) }
    var submittedBanner by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedMediaUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedMediaIsVideo by rememberSaveable { mutableStateOf(false) }
    var showUpiPaymentQr by rememberSaveable { mutableStateOf(true) }

    val selectedMediaUri = remember(selectedMediaUriString) {
        selectedMediaUriString?.let { Uri.parse(it) }
    }
    var photoPreview by remember { mutableStateOf<ImageBitmap?>(null) }

    val errNameText = stringResource(R.string.company_form_err_name)
    val errPhoneText = stringResource(R.string.company_form_err_phone)

    // Zero-permission Android Photo Picker supporting BOTH Photos and Videos!
    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            selectedMediaIsVideo = mime.startsWith("video/")
            selectedMediaUriString = uri.toString()
            submittedBanner = null
        }
    }

    LaunchedEffect(selectedMediaUri, selectedMediaIsVideo) {
        photoPreview = if (selectedMediaUri != null && !selectedMediaIsVideo) {
            loadDownsampledBitmap(context, selectedMediaUri)
        } else {
            null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("company_ad_screen"),
    ) {
        // High-contrast top header with Back button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("company_ad_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.company_page_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.company_contact_badge),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = GoldHighlight,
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
                    .testTag("company_ad_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Hero Banner
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
                        border = BorderStroke(2.dp, GoldBright),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0xFF2B2100), Color(0xFF121212)),
                                    ),
                                )
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(GoldBright),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(32.dp),
                                )
                            }

                            Text(
                                text = stringResource(R.string.company_page_title),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = GoldHighlight,
                                textAlign = TextAlign.Center,
                            )

                            Text(
                                text = stringResource(R.string.company_page_headline),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("company_page_headline"),
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    color = Color(0xFF262626),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.6f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Groups,
                                            contentDescription = null,
                                            tint = GoldHighlight,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Har 3 Video ke baad Ad",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                        )
                                    }
                                }
                                Surface(color = GoldBright, shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = "30s Ad Slot",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.Black,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Server Ad Payment & Approval Status (Pending / Approved / Rejected - Paisa nahi mila, dobara bhejo)
                if (myAdSubmissions.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("my_ad_submissions_status_list"),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Aapke Ad ka Payment Status",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                            )
                            myAdSubmissions.take(4).forEach { sub ->
                                val isRejected = sub.status == SubmissionStatus.REJECTED
                                val isApproved = sub.status == SubmissionStatus.APPROVED
                                val isBlocked = sub.status == SubmissionStatus.BLOCKED_FAKE_UTR
                                val bg = when {
                                    isApproved -> Color(0xFF0F2E1A)
                                    isRejected || isBlocked -> Color(0xFF3B0D0D)
                                    else -> Color(0xFF2B2000)
                                }
                                val borderCol = when {
                                    isApproved -> Color(0xFF4ADE80)
                                    isRejected || isBlocked -> Color(0xFFF87171)
                                    else -> GoldBright
                                }
                                val statusHeading = when (sub.status) {
                                    SubmissionStatus.APPROVED -> "APPROVED — Aapka Ad ab sabko dikh raha hai!"
                                    SubmissionStatus.REJECTED -> stringResource(R.string.ad_rejected_retry_msg)
                                    SubmissionStatus.BLOCKED_FAKE_UTR -> "Fake UTR ki wajah se Ad Block ho gaya hai!"
                                    else -> stringResource(R.string.ad_submitted_for_approval)
                                }
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("my_ad_status_card_${sub.id}"),
                                    color = bg,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.5.dp, borderCol),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = statusHeading,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (isRejected || isBlocked) Color(0xFFFCA5A5) else if (isApproved) Color(0xFF86EFAC) else GoldHighlight,
                                        )
                                        Text(
                                            text = "${sub.companyName} • ${sub.planLabel}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                        )
                                        if (sub.utrNumber.isNotBlank()) {
                                            Text(
                                                text = "UTR / Transaction ID: ${sub.utrNumber}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFFE5E7EB),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Ad Rates: 1 Din - ₹499, 7 Din - ₹1999, 30 Din - ₹4999
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${stringResource(R.string.ad_form_days_heading)} / ${stringResource(R.string.ad_form_price_heading)}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AdPlanCard(
                                title = stringResource(R.string.company_plan_day_title),
                                price = stringResource(R.string.company_plan_day_price),
                                description = stringResource(R.string.company_plan_day_desc),
                                badgeText = "STARTER",
                                selected = selectedPlan == AdPlan.ONE_DAY,
                                onClick = { selectedPlan = AdPlan.ONE_DAY },
                                testTag = "company_plan_day_card",
                                modifier = Modifier.weight(1f),
                            )
                            AdPlanCard(
                                title = stringResource(R.string.company_plan_week_title),
                                price = stringResource(R.string.company_plan_week_price),
                                description = stringResource(R.string.company_plan_week_desc),
                                badgeText = stringResource(R.string.company_plan_popular),
                                selected = selectedPlan == AdPlan.SEVEN_DAYS,
                                onClick = { selectedPlan = AdPlan.SEVEN_DAYS },
                                testTag = "company_plan_week_card",
                                modifier = Modifier.weight(1f),
                            )
                            AdPlanCard(
                                title = stringResource(R.string.company_plan_month_title),
                                price = stringResource(R.string.company_plan_month_price),
                                description = stringResource(R.string.company_plan_month_desc),
                                badgeText = stringResource(R.string.company_plan_best_value),
                                selected = selectedPlan == AdPlan.THIRTY_DAYS,
                                onClick = { selectedPlan = AdPlan.THIRTY_DAYS },
                                testTag = "company_plan_month_card",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Revenue split transparency (70% Malik / 30% Viewer)
                item {
                    RevenueSplitBanner(compact = false)
                }

                // Always-visible Form: Company ka Naam, Mobile Number, Ad ka Video / Photo bhejo
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("company_ad_form_card"),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF161616)),
                        border = BorderStroke(1.5.dp, GoldBright),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.company_form_title),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = GoldHighlight,
                                    )
                                    Text(
                                        text = stringResource(R.string.company_form_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFD1D5DB),
                                    )
                                }
                                Surface(color = GoldBright, shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = selectedPlan.priceText,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.Black,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AdOwnerType.entries.forEach { ownerType ->
                                    val isSelected = selectedOwnerType == ownerType
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedOwnerType = ownerType },
                                        label = {
                                            Text(
                                                text = if (ownerType == AdOwnerType.SELF) "Khud Ka Ad" else "Kisi Aur Ka Ad",
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("ad_owner_chip_${ownerType.name.lowercase()}"),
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
                                value = companyName,
                                onValueChange = {
                                    companyName = it
                                    formError = null
                                    submittedBanner = null
                                },
                                label = { Text(stringResource(R.string.company_form_shop_name_label)) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("company_form_name_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = GoldBright,
                                    unfocusedBorderColor = Color(0xFF525252),
                                    focusedLabelColor = GoldHighlight,
                                    unfocusedLabelColor = Color(0xFFD1D5DB),
                                    cursorColor = GoldBright,
                                ),
                            )

                            OutlinedTextField(
                                value = contactNumber,
                                onValueChange = { input ->
                                    contactNumber = input.filter { it.isDigit() || it == '+' || it == ' ' }.take(14)
                                    formError = null
                                    submittedBanner = null
                                },
                                label = { Text(stringResource(R.string.company_form_phone_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("company_form_phone_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = GoldBright,
                                    unfocusedBorderColor = Color(0xFF525252),
                                    focusedLabelColor = GoldHighlight,
                                    unfocusedLabelColor = Color(0xFFD1D5DB),
                                    cursorColor = GoldBright,
                                ),
                            )

                            // Zero-permission Photo & Video Picker
                            OutlinedButton(
                                onClick = {
                                    mediaPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("company_form_pick_photo_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.5.dp, Color.White),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = GoldHighlight,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = "  " + if (selectedMediaUri != null) {
                                        stringResource(R.string.company_form_change_photo)
                                    } else {
                                        stringResource(R.string.company_form_pick_photo)
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }

                            // Selected Photo Preview or Video Badge
                            if (selectedMediaUri != null) {
                                if (selectedMediaIsVideo) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFF0F2E1A),
                                        border = BorderStroke(1.dp, Color(0xFF4ADE80)),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.VideoFile,
                                                    contentDescription = null,
                                                    tint = Color(0xFF4ADE80),
                                                    modifier = Modifier.size(26.dp),
                                                )
                                                Text(
                                                    text = "Ad Video select ho gaya!",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    selectedMediaUriString = null
                                                    selectedMediaIsVideo = false
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Media hatao",
                                                    tint = Color.White,
                                                )
                                            }
                                        }
                                    }
                                } else if (photoPreview != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(176.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFF0A0A0A)),
                                    ) {
                                        Image(
                                            bitmap = photoPreview!!,
                                            contentDescription = stringResource(R.string.cd_company_ad_photo),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.78f),
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(8.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = Color(0xFF4ADE80),
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Text(
                                                    text = stringResource(R.string.company_form_photo_selected),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { selectedMediaUriString = null },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .testTag("company_form_remove_photo_button"),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.8f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Photo hatao",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (formError != null) {
                                Text(
                                    text = formError!!,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFFCA5A5),
                                    modifier = Modifier.testTag("company_form_error_text"),
                                )
                            }

                            if (submittedBanner != null) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("company_form_success_banner"),
                                    color = Color(0xFF0F2E1A),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFF4ADE80)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = null,
                                            tint = Color(0xFF4ADE80),
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = submittedBanner!!,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                        )
                                    }
                                }
                            }

                            // Prominent prepayment banner: Pehle Paisa Bhejo, Tabhi Ad Chalega
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("company_prepay_banner"),
                                color = Color(0xFF2B2000),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.5.dp, GoldBright),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = stringResource(R.string.ad_prepay_banner),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = GoldHighlight,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = stringResource(R.string.ad_30_percent_notice),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF86EFAC),
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }

                            // UPI se Paisa Bhejo Button -> Shows UPI ID + QR Code!
                            OutlinedButton(
                                onClick = { showUpiPaymentQr = !showUpiPaymentQr },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("company_upi_pay_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.5.dp, Color(0xFF25D366)),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = null,
                                    tint = Color(0xFF4ADE80),
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = "  ${stringResource(R.string.company_upi_pay_cta)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color(0xFF86EFAC),
                                )
                            }

                            if (showUpiPaymentQr) {
                                UpiQrPaymentCard(
                                    amountRupees = selectedPlan.amountRupees,
                                    planLabel = selectedPlan.label,
                                    onShowMessage = onShowMessage,
                                )
                            }

                            val cleanUtrCheck = utrNumber.trim().uppercase().filter { it.isLetterOrDigit() }
                            val isValidUtrReady = cleanUtrCheck.length >= 12 && isPlausibleRealUtr(cleanUtrCheck)

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("company_utr_box"),
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF1F1600),
                                border = BorderStroke(1.5.dp, if (isValidUtrReady) Color(0xFF4ADE80) else GoldBright),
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
                                        Text(
                                            text = stringResource(R.string.ad_utr_box_title),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = GoldHighlight,
                                        )
                                        Surface(
                                            color = if (isValidUtrReady) Color(0xFF4ADE80) else Color(0xFF262626),
                                            shape = RoundedCornerShape(50),
                                        ) {
                                            Text(
                                                text = "${cleanUtrCheck.length}/12",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = if (isValidUtrReady) Color.Black else Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }

                                    Text(
                                        text = stringResource(R.string.ad_utr_phonepe_hint),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )

                                    OutlinedTextField(
                                        value = utrNumber,
                                        onValueChange = { input ->
                                            utrNumber = input.uppercase().filter { it.isLetterOrDigit() }.take(24)
                                            formError = null
                                            submittedBanner = null
                                        },
                                        label = { Text(stringResource(R.string.ad_utr_label)) },
                                        placeholder = {
                                            Text(
                                                text = stringResource(R.string.ad_utr_hint),
                                                color = Color(0xFF9CA3AF),
                                            )
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("company_form_utr_input"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = GoldBright,
                                            unfocusedBorderColor = Color(0xFF525252),
                                            focusedLabelColor = GoldHighlight,
                                            unfocusedLabelColor = Color(0xFFD1D5DB),
                                            cursorColor = GoldBright,
                                        ),
                                    )

                                    if (!isValidUtrReady) {
                                        Text(
                                            text = stringResource(R.string.ad_utr_required_note),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFFFCA5A5),
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    val cleanName = companyName.trim()
                                    val cleanDigits = contactNumber.filter { it.isDigit() }
                                    val cleanUtr = utrNumber.trim().uppercase()
                                    val mediaSummary = when {
                                        selectedMediaUri != null && selectedMediaIsVideo -> "Ad Video Chuna Gaya"
                                        selectedMediaUri != null -> "Ad Photo Chuna Gaya"
                                        else -> "Sirf Details (WhatsApp pe dekhein)"
                                    }
                                    when {
                                        cleanName.isEmpty() -> formError = errNameText
                                        cleanDigits.length < 10 -> formError = errPhoneText
                                        cleanUtr.length < 12 || !isPlausibleRealUtr(cleanUtr) ->
                                            formError = "PhonePe se paisa bhej ke, uska 12 number wala UTR yaha dalo!"
                                        else -> {
                                            formError = null
                                            onSubmitAdToServer(
                                                cleanName,
                                                contactNumber.trim(),
                                                selectedPlan.label,
                                                "${selectedOwnerType.label} • ${selectedPlan.label}",
                                                cleanUtr,
                                                mediaSummary,
                                            )
                                            val ok = ShareAndInstallHelper.sendAdInquiryWithMedia(
                                                context = context,
                                                companyName = cleanName,
                                                contactNumber = contactNumber.trim(),
                                                planLabel = selectedPlan.label,
                                                mediaUri = selectedMediaUri,
                                                isVideo = selectedMediaIsVideo,
                                                adOwnerTypeLabel = selectedOwnerType.label,
                                                utrNumber = cleanUtr,
                                            )
                                            submittedBanner = if (ok) {
                                                "Tumhara Ad Malik ke paas Approval ke liye gaya hai (UTR: $cleanUtr)"
                                            } else {
                                                "Tumhara Ad Malik ke paas Approval ke liye gaya hai (UTR: $cleanUtr)"
                                            }
                                            onShowMessage("Tumhara Ad Malik ke paas Approval ke liye gaya hai")
                                        }
                                    }
                                },
                                enabled = isValidUtrReady,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("company_form_submit_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldBright,
                                    contentColor = Color.Black,
                                    disabledContainerColor = Color(0xFF262626),
                                    disabledContentColor = Color(0xFF9CA3AF),
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Send,
                                    contentDescription = null,
                                    tint = if (isValidUtrReady) Color.Black else Color(0xFF9CA3AF),
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "  ${stringResource(R.string.ad_bhejo_cta)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                )
                            }

                            Text(
                                text = stringResource(R.string.company_form_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD1D5DB),
                            )
                        }
                    }
                }

                // 2 Big Action Buttons BELOW the form: WhatsApp Pe Baat Karo - 8791502271 & Call Karo
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = {
                                val msg = "Namaste, mujhe Video Dekho Paisa Kamao app me apni Company ka Ad lagwana hai (${selectedPlan.label})."
                                val ok = ShareAndInstallHelper.openWhatsAppChat(
                                    context = context,
                                    phone10Digits = ShareAndInstallHelper.OWNER_CONTACT_NUMBER,
                                    message = msg,
                                )
                                if (!ok) {
                                    onShowMessage("WhatsApp open nahi hua. Number: ${ShareAndInstallHelper.OWNER_CONTACT_NUMBER}")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("company_btn_whatsapp"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF25D366),
                                contentColor = Color.Black,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Chat,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "  ${stringResource(R.string.company_btn_whatsapp)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Button(
                            onClick = {
                                val ok = ShareAndInstallHelper.dialOwnerNumber(
                                    context = context,
                                    phone10Digits = ShareAndInstallHelper.OWNER_CONTACT_NUMBER,
                                )
                                if (!ok) {
                                    onShowMessage("Dialer open nahi hua. Call karein: ${ShareAndInstallHelper.OWNER_CONTACT_NUMBER}")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("company_btn_call"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "  ${stringResource(R.string.company_btn_call)} (${ShareAndInstallHelper.OWNER_CONTACT_NUMBER})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            )
                        }
                    }
                }
            }
        }

        MalikContactBar()
    }
}

@Composable
private fun AdPlanCard(
    title: String,
    price: String,
    description: String,
    badgeText: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) Color(0xFF2B2100) else Color(0xFF161616),
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) GoldBright else Color(0xFF3F3F46),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Surface(
                color = if (selected) GoldBright else Color(0xFF262626),
                shape = RoundedCornerShape(50),
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.sp,
                    ),
                    color = if (selected) Color.Black else Color.White,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
            )

            Text(
                text = price,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
                ),
                color = GoldHighlight,
                maxLines = 1,
            )

            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFD1D5DB),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private suspend fun loadDownsampledBitmap(context: Context, uri: Uri): ImageBitmap? =
    withContext(Dispatchers.IO) {
        try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            var sampleSize = 1
            val maxDim = 960
            while (boundsOptions.outWidth / sampleSize > maxDim ||
                boundsOptions.outHeight / sampleSize > maxDim
            ) {
                sampleSize *= 2
            }
            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            }
            bitmap?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
