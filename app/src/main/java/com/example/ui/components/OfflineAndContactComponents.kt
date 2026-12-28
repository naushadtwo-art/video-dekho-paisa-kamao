package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AdSubmissionItem
import com.example.R
import com.example.data.ShareAndInstallHelper
import com.example.model.AdminPayoutSettings
import com.example.model.isPlausibleRealUtr
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight

/**
 * Full-screen high-contrast Offline gate shown whenever internet is disconnected.
 */
@Composable
fun OfflineScreen(
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
            .testTag("offline_screen"),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
            border = BorderStroke(2.dp, GoldBright),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF3F1212)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = Color(0xFFFCA5A5),
                        modifier = Modifier.size(38.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.offline_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(R.string.offline_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD1D5DB),
                    textAlign = TextAlign.Center,
                )

                Button(
                    onClick = onRetryClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("offline_retry_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldBright,
                        contentColor = Color.Black,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "  ${stringResource(R.string.offline_retry_cta)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }
            }
        }
    }
}

/**
 * Single clean CTA button for contacting the app team regarding Video/Ad placement.
 * The phone number is NEVER shown until the user explicitly taps this button.
 */
@Composable
fun OwnerContactCtaButton(
    modifier: Modifier = Modifier,
    prefillMessage: String = "Namaste, mujhe Video Dekho Paisa Kamao app me Video/Ad lagwana hai.",
    buttonTestTag: String = "owner_contact_cta_button",
) {
    var showContactDialog by rememberSaveable { mutableStateOf(false) }

    Button(
        onClick = { showContactDialog = true },
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag(buttonTestTag),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF25D366),
            contentColor = Color.Black,
        ),
    ) {
        Icon(
            imageVector = Icons.Rounded.SupportAgent,
            contentDescription = null,
            tint = Color.Black,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.owner_contact_cta),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

    if (showContactDialog) {
        OwnerContactDialog(
            prefillMessage = prefillMessage,
            onDismiss = { showContactDialog = false },
        )
    }
}

@Composable
fun OwnerContactDialog(
    onDismiss: () -> Unit,
    prefillMessage: String = "Namaste, mujhe Video Dekho Paisa Kamao app me Video/Ad lagwana hai.",
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141414),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFD1D5DB),
        title = {
            Text(
                text = stringResource(R.string.owner_contact_dialog_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.owner_contact_dialog_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD1D5DB),
                )
                Surface(
                    color = Color(0xFF1F1F1F),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GoldBright),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = ShareAndInstallHelper.OWNER_CONTACT_NUMBER,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = GoldHighlight,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(vertical = 12.dp, horizontal = 16.dp)
                            .testTag("owner_contact_revealed_number"),
                    )
                }
                Button(
                    onClick = {
                        ShareAndInstallHelper.openWhatsAppChat(
                            context = context,
                            phone10Digits = ShareAndInstallHelper.OWNER_CONTACT_NUMBER,
                            message = prefillMessage,
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("owner_contact_dialog_whatsapp"),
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
                        text = "WhatsApp Karein",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }
                OutlinedButton(
                    onClick = { ShareAndInstallHelper.dialOwnerNumber(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("owner_contact_dialog_call"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Call Karein",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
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

/**
 * Brand Ads & Trailers inquiry form dialog opened from the Home Contact box.
 * Strictly follows the 5-step NO-UPFRONT-PAYMENT approval flow:
 * Step 1: Naam, Mobile, Company, Ad/Trailer/Video info, Message, optional Photo/Video picker (NO payment UI).
 * Step 2: Submit sends details to Owner's WhatsApp (8791502271) AND saves PENDING_REVIEW in Firestore.
 * Step 3-5: Once Owner approves content (AWAITING_PAYMENT), payment (QR + UPI + UTR) unlocks below.
 */
@Composable
fun BrandAdsContactFormDialog(
    myAdSubmissions: List<AdSubmissionItem> = emptyList(),
    onSubmitForReview: (
        name: String,
        mobile: String,
        company: String,
        adType: String,
        message: String,
        mediaSummary: String,
    ) -> Unit = { _, _, _, _, _, _ -> },
    onSubmitPaymentUtr: (
        submissionId: String,
        companyName: String,
        planLabel: String,
        utrNumber: String,
    ) -> Unit = { _, _, _, _ -> },
    onDismiss: () -> Unit,
    onSubmitted: (String) -> Unit = {},
) {
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf("") }
    var mobileNumber by rememberSaveable { mutableStateOf("") }
    var companyName by rememberSaveable { mutableStateOf("") }
    var adType by rememberSaveable { mutableStateOf("") }
    var messageText by rememberSaveable { mutableStateOf("") }
    var selectedMediaUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedMediaIsVideo by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var submittedForReview by rememberSaveable { mutableStateOf(false) }

    val selectedMediaUri = remember(selectedMediaUriString) {
        selectedMediaUriString?.let { android.net.Uri.parse(it) }
    }
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            selectedMediaIsVideo = mime.startsWith("video/")
            selectedMediaUriString = uri.toString()
            submittedForReview = false
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color(0xFF0A0A0A),
        unfocusedContainerColor = Color(0xFF0A0A0A),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = GoldBright,
        unfocusedBorderColor = Color(0xFF3F3F46),
        focusedLabelColor = GoldHighlight,
        unfocusedLabelColor = Color(0xFF9CA3AF),
        focusedPlaceholderColor = Color(0xFF6B7280),
        unfocusedPlaceholderColor = Color(0xFF6B7280),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141414),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFD1D5DB),
        modifier = Modifier.testTag("brand_ads_contact_form_dialog"),
        title = {
            Text(
                text = stringResource(R.string.home_brand_ads_trailers_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = GoldHighlight,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Pehle form aur video/photo bhejein — is samay koi payment nahi dena hai. Check aur approval ke baad hi payment khulega.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD1D5DB),
                )

                // Step 3-5 status & Owner-unlocked payment section
                AdSubmissionStatusAndPaymentSection(
                    submissions = myAdSubmissions,
                    onSubmitPaymentUtr = onSubmitPaymentUtr,
                    onShowMessage = onSubmitted,
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMessage = null
                        submittedForReview = false
                    },
                    label = { Text(stringResource(R.string.brand_contact_field_name)) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("brand_form_name_input"),
                )

                OutlinedTextField(
                    value = mobileNumber,
                    onValueChange = { raw ->
                        mobileNumber = raw.filter { it.isDigit() }.take(10)
                        errorMessage = null
                        submittedForReview = false
                    },
                    label = { Text(stringResource(R.string.brand_contact_field_mobile)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("brand_form_mobile_input"),
                )

                OutlinedTextField(
                    value = companyName,
                    onValueChange = {
                        companyName = it
                        errorMessage = null
                        submittedForReview = false
                    },
                    label = { Text(stringResource(R.string.brand_contact_field_company)) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("brand_form_company_input"),
                )

                OutlinedTextField(
                    value = adType,
                    onValueChange = {
                        adType = it
                        errorMessage = null
                        submittedForReview = false
                    },
                    label = { Text(stringResource(R.string.brand_contact_field_ad_type)) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("brand_form_ad_type_input"),
                )

                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    label = { Text(stringResource(R.string.brand_contact_field_message)) },
                    minLines = 2,
                    maxLines = 4,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("brand_form_message_input"),
                )

                // Zero-permission Photo / Video picker
                OutlinedButton(
                    onClick = {
                        mediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("brand_form_pick_media_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (selectedMediaUri != null) Color(0xFF4ADE80) else Color.White),
                ) {
                    Icon(
                        imageVector = if (selectedMediaIsVideo) Icons.Rounded.VideoFile else Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = if (selectedMediaUri != null) Color(0xFF4ADE80) else GoldHighlight,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            selectedMediaUri != null && selectedMediaIsVideo -> "Video Chuna Gaya (Badlein)"
                            selectedMediaUri != null -> "Photo Chuna Gaya (Badlein)"
                            else -> "Video / Photo Chunein"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }

                // Clear safety rules — NO payment/QR/UPI/UTR in Step 1!
                AdSafetyNoticeBox()

                if (submittedForReview) {
                    Surface(
                        color = Color(0xFF0F2E1A),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF4ADE80)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Form check ke liye bhej diya gaya! Owner approval ke baad hi payment ka option khulega.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF86EFAC),
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFFCA5A5),
                        modifier = Modifier.testTag("brand_form_error_text"),
                    )
                }

                Button(
                    onClick = {
                        val cleanName = name.trim()
                        val cleanMobile = mobileNumber.filter { it.isDigit() }
                        val cleanCompany = companyName.trim()
                        val cleanAdType = adType.trim()
                        val mediaSummary = when {
                            selectedMediaUri != null && selectedMediaIsVideo -> "Video Chuna Gaya"
                            selectedMediaUri != null -> "Photo Chuna Gaya"
                            else -> "WhatsApp par attach karenge"
                        }
                        when {
                            cleanName.length < 2 -> errorMessage = "Kripya apna Naam likhein."
                            cleanMobile.length != 10 -> errorMessage = "Sahi 10-digit Mobile Number daalein."
                            cleanCompany.length < 2 -> errorMessage = "Kripya Company ka Naam likhein."
                            cleanAdType.length < 2 -> errorMessage = "Batayein Ad / Trailer / Video kis cheez ka hai."
                            else -> {
                                errorMessage = null
                                onSubmitForReview(
                                    cleanName,
                                    cleanMobile,
                                    cleanCompany,
                                    cleanAdType,
                                    messageText.trim(),
                                    mediaSummary,
                                )
                                ShareAndInstallHelper.sendAdReviewRequestWhatsApp(
                                    context = context,
                                    sourceLabel = "Brand Ads & Trailers",
                                    name = cleanName,
                                    mobileNumber = cleanMobile,
                                    companyName = cleanCompany,
                                    adType = cleanAdType,
                                    messageText = messageText.trim(),
                                    mediaUri = selectedMediaUri,
                                    isVideo = selectedMediaIsVideo,
                                    mediaSummary = mediaSummary,
                                )
                                submittedForReview = true
                                onSubmitted("Form check ke liye WhatsApp par khul gaya! Approval ke baad payment khulega.")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("brand_form_submit_button"),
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
                        text = stringResource(R.string.brand_contact_submit_cta),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }

                // Owner number stays visible right below the form
                Surface(
                    color = Color(0xFF1F1F1F),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GoldBright),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = ShareAndInstallHelper.OWNER_CONTACT_NUMBER,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = GoldHighlight,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(vertical = 12.dp, horizontal = 16.dp)
                            .testTag("owner_contact_revealed_number"),
                    )
                }

                OutlinedButton(
                    onClick = { ShareAndInstallHelper.dialOwnerNumber(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("owner_contact_dialog_call"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Call Karein",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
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
