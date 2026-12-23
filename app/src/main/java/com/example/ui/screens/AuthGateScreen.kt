package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhoneLocked
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.google.firebase.auth.PhoneAuthProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.checkPendingGoogleAuthResult
import com.example.data.isFirebaseAppConfigured
import com.example.data.launchGoogleOAuthWebSignIn
import com.example.data.onGoogleSignInClicked
import com.example.data.sendPhoneOtp
import com.example.data.verifyPhoneOtpCode
import com.example.model.VideoItem
import com.example.ui.components.BrandLogoBadge
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import kotlinx.coroutines.delay

/**
 * High-contrast Black & White Sign-In gate shown before accessing Video Dekho Paisa Kamao.
 * Supports both Mobile Number OTP Login and Google Sign-In, with a live video preview reel.
 */
@Composable
fun AuthGateScreen(
    previewVideos: List<VideoItem>,
    onAuthSuccess: () -> Unit,
    onDismiss: () -> Unit,
    onWatchPreviewVideo: (VideoItem) -> Unit,
    allowDismiss: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val firebaseReady = remember(context) { isFirebaseAppConfigured(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var phoneInput by rememberSaveable { mutableStateOf("") }
    var otpCodeInput by rememberSaveable { mutableStateOf("") }
    var verificationId by rememberSaveable { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendCooldownSec by rememberSaveable { mutableIntStateOf(0) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isOtpLoading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        checkPendingGoogleAuthResult(
            context = context,
            onAuthSuccess = {
                isLoading = false
                isOtpLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                isOtpLoading = false
                errorMessage = msg
            },
            scope = scope,
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                checkPendingGoogleAuthResult(
                    context = context,
                    onAuthSuccess = {
                        isLoading = false
                        isOtpLoading = false
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        isLoading = false
                        isOtpLoading = false
                        errorMessage = msg
                    },
                    scope = scope,
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(verificationId, resendCooldownSec) {
        if (verificationId != null && resendCooldownSec > 0) {
            delay(1000L)
            resendCooldownSec -= 1
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("auth_gate_screen"),
    ) {
        if (allowDismiss) {
            // Top Close Button (48dp touch target)
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .testTag("auth_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.player_close),
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 480.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            BrandLogoBadge(size = 86.dp, borderWidth = 3.dp)

            // Crisp PURE WHITE Title on PURE BLACK background (fixed!)
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("auth_app_title"),
            )

            Text(
                text = stringResource(R.string.auth_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFE5E7EB),
                textAlign = TextAlign.Center,
            )

            Surface(
                color = Color(0xFF1A1A1A),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, GoldBright),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = GoldHighlight,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.auth_login_first_banner),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = GoldHighlight,
                    )
                }
            }

            Surface(
                color = Color(0xFF111827),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, Color(0xFF374151)),
            ) {
                Text(
                    text = stringResource(R.string.auth_fraud_badge),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFE5E7EB),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                )
            }

            if (!firebaseReady) {
                Surface(
                    color = Color(0xFF451A03),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GoldBright),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("firebase_missing_warning"),
                ) {
                    Text(
                        text = "Firebase config (app/google-services.json) missing hai — OTP & Google Login ke liye sahi google-services.json ke sath APK build karein.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = GoldHighlight,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            if (infoMessage != null) {
                Surface(
                    color = Color(0xFF0D2818),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF25D366)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_info_banner"),
                ) {
                    Text(
                        text = infoMessage ?: "",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFDCFCE7),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            if (errorMessage != null) {
                Surface(
                    color = Color(0xFF3F1212),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFF87171)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_error_banner"),
                ) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            // Mobile Number OTP Login Card (1 Phone = 1 Account)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_phone_otp_card"),
                shape = RoundedCornerShape(18.dp),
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            tint = GoldHighlight,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.auth_phone_otp_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = GoldHighlight,
                        )
                    }

                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { input ->
                            phoneInput = input.filter { it.isDigit() }.take(10)
                            errorMessage = null
                        },
                        enabled = !isLoading && verificationId == null,
                        label = { Text(stringResource(R.string.auth_phone_label)) },
                        prefix = { Text("+91 ", color = GoldHighlight, fontWeight = FontWeight.Bold) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phone_number_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            disabledTextColor = Color(0xFFD1D5DB),
                            focusedBorderColor = GoldBright,
                            unfocusedBorderColor = Color(0xFF525252),
                            disabledBorderColor = Color(0xFF3F3F46),
                            focusedLabelColor = GoldHighlight,
                            unfocusedLabelColor = Color(0xFFD1D5DB),
                            disabledLabelColor = Color(0xFF9CA3AF),
                            cursorColor = GoldBright,
                        ),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                isLoading = true
                                isOtpLoading = true
                                errorMessage = null
                                infoMessage = "OTP bheja ja raha hai…"
                                sendPhoneOtp(
                                    context = context,
                                    rawPhone = phoneInput,
                                    resendToken = resendToken,
                                    onCodeSent = { verId, token ->
                                        isLoading = false
                                        isOtpLoading = false
                                        verificationId = verId
                                        resendToken = token
                                        resendCooldownSec = 30
                                        infoMessage = "+91 $phoneInput par 6-digit OTP bhej diya gaya hai! Messages check karein."
                                    },
                                    onAutoVerified = {
                                        isLoading = false
                                        isOtpLoading = false
                                        onAuthSuccess()
                                    },
                                    onError = { msg ->
                                        isLoading = false
                                        isOtpLoading = false
                                        infoMessage = null
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                )
                            },
                            enabled = !isLoading && phoneInput.length == 10 && (verificationId == null || resendCooldownSec == 0),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("send_otp_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldBright,
                                contentColor = Color.Black,
                                disabledContainerColor = Color(0xFF262626),
                                disabledContentColor = Color(0xFF9CA3AF),
                            ),
                        ) {
                            if (isOtpLoading && verificationId == null) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = GoldBright,
                                    strokeWidth = 2.5.dp,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "OTP Bhej rahe hain…",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    maxLines = 1,
                                )
                            } else {
                                Text(
                                    text = when {
                                        verificationId == null -> stringResource(R.string.auth_otp_send_cta)
                                        resendCooldownSec > 0 -> "Dobara OTP (${resendCooldownSec}s)"
                                        else -> "Dobara OTP Bhejo"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    maxLines = 1,
                                )
                            }
                        }

                        if (verificationId != null) {
                            OutlinedButton(
                                onClick = {
                                    verificationId = null
                                    resendToken = null
                                    resendCooldownSec = 0
                                    otpCodeInput = ""
                                    infoMessage = null
                                    errorMessage = null
                                },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("change_phone_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0xFF71717A)),
                            ) {
                                Text(
                                    text = stringResource(R.string.auth_change_phone_cta),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFFFCA5A5),
                            modifier = Modifier.testTag("otp_inline_error_text"),
                        )
                    } else if (infoMessage != null) {
                        Text(
                            text = infoMessage ?: "",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFF86EFAC),
                            modifier = Modifier.testTag("otp_inline_info_text"),
                        )
                    }

                    if (verificationId != null) {
                        OutlinedTextField(
                            value = otpCodeInput,
                            onValueChange = { input ->
                                otpCodeInput = input.filter { it.isDigit() }.take(6)
                                errorMessage = null
                            },
                            label = { Text(stringResource(R.string.auth_otp_code_label)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_code_input"),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFF25D366),
                                unfocusedBorderColor = Color(0xFF525252),
                                focusedLabelColor = Color(0xFF86EFAC),
                                unfocusedLabelColor = Color(0xFFD1D5DB),
                                cursorColor = Color(0xFF25D366),
                            ),
                        )

                        Button(
                            onClick = {
                                val verId = verificationId ?: return@Button
                                isLoading = true
                                errorMessage = null
                                verifyPhoneOtpCode(
                                    verificationId = verId,
                                    smsCode = otpCodeInput,
                                    onSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onError = { msg ->
                                        isLoading = false
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                )
                            },
                            enabled = !isLoading && otpCodeInput.length == 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("verify_otp_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF25D366),
                                contentColor = Color.Black,
                                disabledContainerColor = Color(0xFF262626),
                                disabledContentColor = Color(0xFF9CA3AF),
                            ),
                        ) {
                            Text(
                                text = stringResource(R.string.auth_otp_verify_cta),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            )
                        }
                    }
                }
            }

            Text(
                text = "YA (OR)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF9CA3AF),
            )

            // PURE WHITE Sign in with Google button with bold BLACK text (requested!)
            Button(
                onClick = {
                    isLoading = true
                    isOtpLoading = false
                    errorMessage = null
                    infoMessage = null
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        onAuthCancelled = {
                            isLoading = false
                            infoMessage = "Google popup band hua — dobara try karein ya niche 'Browser se Google Login' dabayein."
                        },
                    )
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("google_sign_in_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black,
                    disabledContainerColor = Color(0xFFD1D5DB),
                    disabledContentColor = Color.Black,
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
            ) {
                if (isLoading && !isOtpLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.Black,
                        strokeWidth = 2.5.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.auth_google_cta),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                        ),
                        color = Color.Black,
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    isLoading = true
                    isOtpLoading = false
                    errorMessage = null
                    infoMessage = null
                    launchGoogleOAuthWebSignIn(
                        context = context,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        onAuthCancelled = {
                            isLoading = false
                            infoMessage = "Browser Google Login cancel hua."
                        },
                    )
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("google_browser_sign_in_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, GoldBright),
            ) {
                Text(
                    text = "Browser se Google Login (Alternate)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = GoldHighlight,
                )
            }

            Text(
                text = stringResource(R.string.auth_google_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFD1D5DB),
                textAlign = TextAlign.Center,
            )

            if (errorMessage != null) {
                Surface(
                    color = Color(0xFF3F1212),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFF87171)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_google_error_banner"),
                ) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // LIVE PLAYING VIDEO SHOWCASE right below the Sign In button!
            if (previewVideos.isNotEmpty()) {
                LivePlayingVideoPreviewCard(
                    videos = previewVideos,
                    onClickVideo = onWatchPreviewVideo,
                )
            }
        }
    }
}

/**
 * Animated auto-playing entertainment video preview reel so visitors see videos
 * actively playing right on Login & Home screens!
 */
@Composable
fun LivePlayingVideoPreviewCard(
    videos: List<VideoItem>,
    onClickVideo: (VideoItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (videos.isEmpty()) return
    var currentIndex by remember { mutableIntStateOf(0) }
    val activeItem = videos[currentIndex % videos.size]

    // Auto-rotate live preview every 5 seconds
    LaunchedEffect(videos.size) {
        while (true) {
            delay(5000L)
            currentIndex = (currentIndex + 1) % videos.size
        }
    }

    val motion = rememberInfiniteTransition(label = "liveVideoMotion")
    val barPulse by motion.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "eqPulse",
    )
    val playbackProgress by motion.animateFloat(
        initialValue = 0.05f,
        targetValue = 0.98f,
        animationSpec = infiniteRepeatable(
            animation = tween(5000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "playbackLine",
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClickVideo(activeItem) }
            .testTag("live_video_preview_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
        border = BorderStroke(1.5.dp, GoldBright),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black),
            ) {
                Crossfade(
                    targetState = activeItem,
                    animationSpec = tween(durationMillis = 420),
                    label = "livePreviewFade",
                ) { item ->
                    val thumbRes = item.thumbnailRes
                    if (thumbRes != null) {
                        Image(
                            painter = painterResource(id = thumbRes),
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0xFF1F1A00), Color.Black),
                                    ),
                                ),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.85f),
                                ),
                            ),
                        ),
                )

                // Top LIVE badge + equalizer
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = Color(0xFFDC2626),
                        shape = RoundedCornerShape(50),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                            )
                            Text(
                                text = "CHAL RAHA HAI",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                            )
                        }
                    }

                    Canvas(
                        modifier = Modifier
                            .width(34.dp)
                            .height(14.dp),
                    ) {
                        val bars = 4
                        val gap = 3.dp.toPx()
                        val bw = (size.width - gap * (bars - 1)) / bars
                        for (i in 0 until bars) {
                            val h = size.height * (if (i % 2 == 0) barPulse else (1.25f - barPulse).coerceIn(0.25f, 1f))
                            drawRoundRect(
                                color = GoldHighlight,
                                topLeft = Offset(i * (bw + gap), size.height - h),
                                size = Size(bw, h),
                                cornerRadius = CornerRadius(3f, 3f),
                            )
                        }
                    }
                }

                // Center Play button
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_video),
                        tint = Color.Black,
                        modifier = Modifier.size(34.dp),
                    )
                }

                // Bottom overlay title + moving progress bar
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = activeItem.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = GoldBright,
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = "${activeItem.viewCount} Views",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { playbackProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(50)),
                        color = GoldHighlight,
                        trackColor = Color.White.copy(alpha = 0.3f),
                    )
                }
            }
        }
    }
}

@Composable
fun DeviceLockedScreen(
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SecurityStopScreen(
        icon = Icons.Rounded.PhoneLocked,
        title = stringResource(R.string.device_locked_title),
        message = stringResource(R.string.device_locked_message),
        actionLabel = stringResource(R.string.sign_out_cta),
        onAction = onSignOut,
        tag = "device_locked_screen",
        modifier = modifier,
    )
}

@Composable
fun AccountBlockedScreen(
    reason: String,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val message = if (reason.isNotBlank()) {
        "${stringResource(R.string.account_blocked_message)}\n($reason)"
    } else {
        stringResource(R.string.account_blocked_message)
    }
    SecurityStopScreen(
        icon = Icons.Rounded.Block,
        title = stringResource(R.string.account_blocked_title),
        message = message,
        actionLabel = stringResource(R.string.sign_out_cta),
        onAction = onSignOut,
        tag = "account_blocked_screen",
        modifier = modifier,
    )
}

@Composable
private fun SecurityStopScreen(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
            border = BorderStroke(2.dp, Color(0xFFEF4444)),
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
                        .background(Color(0xFF3F1212)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color(0xFFF87171),
                        modifier = Modifier.size(34.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFE5E7EB),
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                    ),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}
