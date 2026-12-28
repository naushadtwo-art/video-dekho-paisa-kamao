package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.VideoFile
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.model.VideoCategory
import com.example.ui.components.AdSafetyNoticeBox
import com.example.ui.components.AdSubmissionStatusAndPaymentSection
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight

/**
 * Full-screen "Apni Video Lagwao / Apna Prachar Karwao" submission form.
 * Strictly unified 5-step NO-UPFRONT-PAYMENT flow (identical to Brand Ads & Trailers):
 * Step 1: Naam, Mobile Number, Company ka Naam, Ad/Trailer/Video info, Message, Photo/Video picker (NO payment UI).
 * Step 2: Submit sends details to Owner's WhatsApp (8791502271) AND saves PENDING_REVIEW in Firestore.
 * Step 3-5: Once Owner approves content (AWAITING_PAYMENT), payment (QR + UPI + UTR) unlocks below.
 */
@Composable
fun SubmitVideoScreen(
    onBack: () -> Unit,
    onSubmitToServer: (title: String, name: String, phone: String, category: VideoCategory, videoUrl: String) -> Unit,
    myAdSubmissions: List<AdSubmissionItem> = emptyList(),
    onSubmitAdForReview: (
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
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var submitterName by rememberSaveable { mutableStateOf("") }
    var submitterPhone by rememberSaveable { mutableStateOf("") }
    var companyName by rememberSaveable { mutableStateOf("") }
    var adType by rememberSaveable { mutableStateOf("") }
    var messageText by rememberSaveable { mutableStateOf("") }
    var selectedMediaUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedMediaIsVideo by rememberSaveable { mutableStateOf(false) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }
    var submittedSuccess by rememberSaveable { mutableStateOf(false) }

    val selectedMediaUri = remember(selectedMediaUriString) {
        selectedMediaUriString?.let { Uri.parse(it) }
    }

    // Zero-permission Android Photo/Video Picker
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            selectedMediaIsVideo = mime.startsWith("video/")
            selectedMediaUriString = uri.toString()
            submittedSuccess = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("submit_video_screen"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("submit_video_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = Color.White,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.submit_video_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                )
                Text(
                    text = "Pehle check, phir approval, phir payment",
                    style = MaterialTheme.typography.labelSmall,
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
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Step 3-5 status & Owner-unlocked payment section
                if (myAdSubmissions.isNotEmpty()) {
                    item {
                        AdSubmissionStatusAndPaymentSection(
                            submissions = myAdSubmissions,
                            onSubmitPaymentUtr = onSubmitPaymentUtr,
                            onShowMessage = onShowMessage,
                        )
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
                        border = BorderStroke(1.5.dp, GoldBright),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Is samay koi payment nahi dena hai. Apni details aur video/photo bhejein — Owner check aur approval ke baad hi payment khulega.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                            )

                            OutlinedTextField(
                                value = submitterName,
                                onValueChange = { submitterName = it; errorText = null; submittedSuccess = false },
                                label = { Text(stringResource(R.string.brand_contact_field_name)) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("submit_video_name_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = darkFieldColors(),
                            )

                            OutlinedTextField(
                                value = submitterPhone,
                                onValueChange = { input ->
                                    submitterPhone = input.filter { it.isDigit() }.take(10)
                                    errorText = null
                                    submittedSuccess = false
                                },
                                label = { Text(stringResource(R.string.brand_contact_field_mobile)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("submit_video_phone_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = darkFieldColors(),
                            )

                            OutlinedTextField(
                                value = companyName,
                                onValueChange = { companyName = it; errorText = null; submittedSuccess = false },
                                label = { Text(stringResource(R.string.brand_contact_field_company)) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("submit_video_company_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = darkFieldColors(),
                            )

                            OutlinedTextField(
                                value = adType,
                                onValueChange = { adType = it; errorText = null; submittedSuccess = false },
                                label = { Text(stringResource(R.string.brand_contact_field_ad_type)) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("submit_video_title_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = darkFieldColors(),
                            )

                            OutlinedTextField(
                                value = messageText,
                                onValueChange = { messageText = it; errorText = null },
                                label = { Text(stringResource(R.string.brand_contact_field_message)) },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("submit_video_message_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = darkFieldColors(),
                            )

                            OutlinedButton(
                                onClick = {
                                    mediaPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("submit_video_pick_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.5.dp, Color.White),
                            ) {
                                Icon(
                                    imageVector = if (selectedMediaIsVideo) Icons.Rounded.VideoFile else Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = GoldHighlight,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = when {
                                        selectedMediaUri != null && selectedMediaIsVideo -> "  Video Badlein"
                                        selectedMediaUri != null -> "  Photo Badlein"
                                        else -> "  Video / Photo Chunein"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }

                            if (selectedMediaUri != null) {
                                Surface(
                                    color = Color(0xFF0F2E1A),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFF4ADE80)),
                                    modifier = Modifier.fillMaxWidth(),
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
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = Color(0xFF4ADE80),
                                            )
                                            Text(
                                                text = if (selectedMediaIsVideo) "Video select ho gaya!" else "Photo select ho gaya!",
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            )
                                        }
                                        IconButton(onClick = { selectedMediaUriString = null; selectedMediaIsVideo = false }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Hatao",
                                                tint = Color.White,
                                            )
                                        }
                                    }
                                }
                            }

                            // Clear safety rules — NO payment/QR/UPI/UTR in Step 1!
                            AdSafetyNoticeBox()

                            if (errorText != null) {
                                Text(
                                    text = errorText!!,
                                    color = Color(0xFFFCA5A5),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }

                            if (submittedSuccess) {
                                Surface(
                                    color = Color(0xFF0F2E1A),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFF4ADE80)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF4ADE80),
                                        )
                                        Text(
                                            text = "Form check ke liye bhej diya gaya! Owner check karke approval dega, tabhi payment khulega.",
                                            color = Color.White,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    val n = submitterName.trim()
                                    val p = submitterPhone.filter { it.isDigit() }
                                    val c = companyName.trim()
                                    val a = adType.trim()
                                    val mediaSummary = when {
                                        selectedMediaUri != null && selectedMediaIsVideo -> "Video Chuna Gaya"
                                        selectedMediaUri != null -> "Photo Chuna Gaya"
                                        else -> "WhatsApp par attach karenge"
                                    }
                                    when {
                                        n.length < 2 -> errorText = "Apna Naam likhein."
                                        p.length != 10 -> errorText = "Sahi 10-digit Mobile Number daalein."
                                        c.length < 2 -> errorText = "Company ka Naam likhein."
                                        a.length < 2 -> errorText = "Batayein Ad / Trailer / Video kis cheez ka hai."
                                        else -> {
                                            errorText = null
                                            onSubmitAdForReview(n, p, c, a, messageText.trim(), mediaSummary)
                                            ShareAndInstallHelper.sendAdReviewRequestWhatsApp(
                                                context = context,
                                                sourceLabel = "Apni Video Lagwao / Apna Prachar Karwao",
                                                name = n,
                                                mobileNumber = p,
                                                companyName = c,
                                                adType = a,
                                                messageText = messageText.trim(),
                                                mediaUri = selectedMediaUri,
                                                isVideo = selectedMediaIsVideo,
                                                mediaSummary = mediaSummary,
                                            )
                                            submittedSuccess = true
                                            onShowMessage("Form check ke liye bhej diya gaya! Approval ke baad payment khulega.")
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("submit_video_send_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldBright,
                                    contentColor = Color.Black,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Send,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "  ${stringResource(R.string.brand_contact_submit_cta)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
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
private fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = GoldBright,
    unfocusedBorderColor = Color(0xFF525252),
    focusedLabelColor = GoldHighlight,
    unfocusedLabelColor = Color(0xFFD1D5DB),
    cursorColor = GoldBright,
)
