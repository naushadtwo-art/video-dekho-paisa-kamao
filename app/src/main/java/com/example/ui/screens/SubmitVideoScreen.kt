package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.VideoCall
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
import com.example.model.VideoCategory
import com.example.ui.components.MalikContactBar
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight

/**
 * Full-screen "APNI VIDEO LAGWAO" submission form.
 * Saves a PENDING request in Firestore for MALIK KA CONTROL approval AND opens WhatsApp (8791502271)
 * with the selected video attached. Video goes live strictly after Malik presses YES.
 */
@Composable
fun SubmitVideoScreen(
    onBack: () -> Unit,
    onSubmitToServer: (title: String, name: String, phone: String, category: VideoCategory, videoUrl: String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var title by rememberSaveable { mutableStateOf("") }
    var submitterName by rememberSaveable { mutableStateOf("") }
    var submitterPhone by rememberSaveable { mutableStateOf("") }
    var videoUrl by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(VideoCategory.COMEDY) }
    var selectedVideoUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }
    var submittedSuccess by rememberSaveable { mutableStateOf(false) }

    val selectedVideoUri = remember(selectedVideoUriString) {
        selectedVideoUriString?.let { Uri.parse(it) }
    }
    val categories = remember { VideoCategory.entries.filter { it != VideoCategory.ALL } }

    // Zero-permission Android Photo/Video Picker
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            selectedVideoUriString = uri.toString()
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
                    text = "Malik YES dabayega tabhi Video sabko dikhegi",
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
                                text = stringResource(R.string.submit_video_subtitle),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                            )

                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it; errorText = null; submittedSuccess = false },
                                label = { Text("Video ka Title") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("submit_video_title_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = darkFieldColors(),
                            )

                            OutlinedTextField(
                                value = submitterName,
                                onValueChange = { submitterName = it; errorText = null; submittedSuccess = false },
                                label = { Text("Aapka Naam") },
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
                                    submitterPhone = input.filter { it.isDigit() || it == '+' }.take(14)
                                    errorText = null
                                    submittedSuccess = false
                                },
                                label = { Text("Mobile / WhatsApp Number") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("submit_video_phone_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = darkFieldColors(),
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                categories.forEach { cat ->
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                        label = { Text(cat.label) },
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
                                value = videoUrl,
                                onValueChange = { videoUrl = it; errorText = null },
                                label = { Text("Video Link (YouTube / Drive — Optional)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("submit_video_url_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = darkFieldColors(),
                            )

                            OutlinedButton(
                                onClick = {
                                    videoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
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
                                    imageVector = Icons.Rounded.VideoCall,
                                    contentDescription = null,
                                    tint = GoldHighlight,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = if (selectedVideoUri != null) "  Video Badlo" else "  Gallery Se Video Chuno",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }

                            if (selectedVideoUri != null) {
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
                                                imageVector = Icons.Rounded.VideoFile,
                                                contentDescription = null,
                                                tint = Color(0xFF4ADE80),
                                            )
                                            Text(
                                                text = "Video select ho gaya!",
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            )
                                        }
                                        IconButton(onClick = { selectedVideoUriString = null }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Hatao",
                                                tint = Color.White,
                                            )
                                        }
                                    }
                                }
                            }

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
                                            text = "Request Malik ke paas Pending list me bhej di gayi hai! Malik YES dabayega tabhi sabko dikhegi.",
                                            color = Color.White,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    val t = title.trim()
                                    val n = submitterName.trim()
                                    val p = submitterPhone.filter { it.isDigit() }
                                    when {
                                        t.length < 2 -> errorText = "Video ka Title likhein."
                                        n.length < 2 -> errorText = "Apna Naam likhein."
                                        p.length < 10 -> errorText = "Sahi 10-digit Mobile Number daalein."
                                        selectedVideoUri == null && videoUrl.trim().isEmpty() ->
                                            errorText = "Gallery se Video chunein ya Video Link daalein."
                                        else -> {
                                            errorText = null
                                            onSubmitToServer(t, n, submitterPhone.trim(), selectedCategory, videoUrl.trim())
                                            ShareAndInstallHelper.sendVideoSubmissionWithMedia(
                                                context = context,
                                                title = t,
                                                submitterName = n,
                                                submitterPhone = submitterPhone.trim(),
                                                categoryLabel = selectedCategory.label,
                                                videoUrl = videoUrl.trim(),
                                                mediaUri = selectedVideoUri,
                                            )
                                            submittedSuccess = true
                                            onShowMessage("Video Malik approval ke liye bhej di gayi hai!")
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
                                    text = "  Malik Ko Video Bhejo",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                )
                            }
                        }
                    }
                }
            }
        }

        MalikContactBar()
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
