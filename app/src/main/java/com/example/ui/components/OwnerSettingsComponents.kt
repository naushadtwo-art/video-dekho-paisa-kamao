package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight

private const val OWNER_SECRET_PIN = "8791"
private const val SEVEN_TAP_COUNT = 7
private const val TAP_WINDOW_MS = 2500L

/**
 * Tracks 7 silent consecutive taps without exposing any hint or UI feedback on taps 1..6.
 */
@Composable
private fun rememberSevenTapHandler(onUnlocked: () -> Unit): () -> Unit {
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }
    return remember(onUnlocked) {
        {
            val now = System.currentTimeMillis()
            val next = if (now - lastTapMs <= TAP_WINDOW_MS) tapCount + 1 else 1
            lastTapMs = now
            if (next >= SEVEN_TAP_COUNT) {
                tapCount = 0
                lastTapMs = 0L
                onUnlocked()
            } else {
                tapCount = next
            }
        }
    }
}

/**
 * Ordinary Settings dialog visible to users.
 * Tapping "App Version" 7 times silently triggers the Owner PIN prompt.
 */
@Composable
fun SettingsDialog(
    accountLabel: String,
    isVerifiedOwner: Boolean = false,
    onOpenOwnerControl: () -> Unit = {},
    onOpenOwnerPinPrompt: () -> Unit = {},
    onDismiss: () -> Unit,
) {

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141414),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFD1D5DB),
        modifier = Modifier.testTag("settings_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (accountLabel.isNotBlank()) {
                    Surface(
                        color = Color(0xFF1F1F1F),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF333333)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.wallet_account_card_title),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF9CA3AF),
                            )
                            Text(
                                text = accountLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }
                }

                OwnerContactCtaButton(buttonTestTag = "settings_contact_button")

                if (isVerifiedOwner) {
                    Button(
                        onClick = {
                            onDismiss()
                            onOpenOwnerControl()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldBright,
                            contentColor = Color.Black,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_owner_control_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.owner_panel_title),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        )
                    }
                }

                // App Version row (plain info row — Owner Control is visible ONLY for verified Owner email)
                Surface(
                    color = Color(0xFF1F1F1F),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF2D2D2D)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .testTag("settings_version_row"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = Color(0xFF9CA3AF),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.settings_version_label),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = Color.White,
                            )
                        }
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFD1D5DB),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("settings_close_button"),
            ) {
                Text(
                    text = stringResource(R.string.player_close),
                    color = GoldHighlight,
                )
            }
        },
    )
}

/**
 * Clean PIN dialog triggered by 7 taps.
 * Exact PIN "8791" opens Owner Control Panel; any wrong PIN silently closes and does NOTHING.
 */
@Composable
fun OwnerPinDialog(
    onPinMatched: () -> Unit,
    onDismiss: () -> Unit,
) {
    var pinInput by rememberSaveable { mutableStateOf("") }

    val submitPin: () -> Unit = {
        val cleaned = pinInput.trim()
        pinInput = ""
        if (cleaned == OWNER_SECRET_PIN) {
            onPinMatched()
        } else {
            // Strict requirement: do nothing on wrong PIN (silent dismiss, zero error/toast).
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = {
            pinInput = ""
            onDismiss()
        },
        containerColor = Color(0xFF141414),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFD1D5DB),
        modifier = Modifier.testTag("owner_pin_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.owner_pin_dialog_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                )
            }
        },
        text = {
            OutlinedTextField(
                value = pinInput,
                onValueChange = { raw ->
                    pinInput = raw.filter { it.isDigit() }.take(4)
                },
                label = { Text(stringResource(R.string.owner_pin_dialog_hint)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { submitPin() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GoldBright,
                    unfocusedBorderColor = Color(0xFF4B5563),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedLabelColor = GoldHighlight,
                    unfocusedLabelColor = Color(0xFF9CA3AF),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("owner_pin_input"),
            )
        },
        confirmButton = {
            Button(
                onClick = submitPin,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldBright,
                    contentColor = Color.Black,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("owner_pin_submit_button"),
            ) {
                Text(
                    text = stringResource(R.string.owner_pin_confirm),
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    pinInput = ""
                    onDismiss()
                },
                modifier = Modifier.testTag("owner_pin_cancel_button"),
            ) {
                Text(
                    text = stringResource(R.string.player_close),
                    color = Color(0xFFD1D5DB),
                )
            }
        },
    )
}

/**
 * Hidden Owner Control Panel for globally enabling or disabling the entire app via Firestore.
 */
@Composable
fun OwnerControlPanelDialog(
    isAppEnabled: Boolean,
    isUpdating: Boolean,
    feedbackMessage: String?,
    onToggleAppEnabled: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    minRequiredVersionCode: Int = 1,
    onRequireMinVersionCode: (Int) -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141414),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFD1D5DB),
        modifier = Modifier.testTag("owner_control_panel_dialog"),
        title = {
            Text(
                text = stringResource(R.string.owner_panel_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = GoldHighlight,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    color = if (isAppEnabled) Color(0xFF064E3B) else Color(0xFF450A0A),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isAppEnabled) Color(0xFF10B981) else Color(0xFFEF4444),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (isAppEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = if (isAppEnabled) {
                                "STATUS: APP CHALU HAI (Sabhi Users)"
                            } else {
                                "STATUS: APP BAND HAI (Sabhi Users)"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                    }
                }

                Surface(
                    color = Color(0xFF1F1F1F),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GoldBright),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.owner_panel_switch_label),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                            )
                            Text(
                                text = stringResource(R.string.owner_panel_switch_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD1D5DB),
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Switch(
                            checked = isAppEnabled,
                            onCheckedChange = onToggleAppEnabled,
                            enabled = !isUpdating,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.Black,
                                checkedTrackColor = Color(0xFF10B981),
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFFDC2626),
                            ),
                            modifier = Modifier.testTag("owner_app_enabled_switch"),
                        )
                    }
                }

                Surface(
                    color = Color(0xFF1F1F1F),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFF374151)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.owner_panel_update_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                        Text(
                            text = stringResource(R.string.owner_panel_update_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD1D5DB),
                        )
                        Text(
                            text = "Current APK: Version ${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE}) • Min Limit: Code $minRequiredVersionCode",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = GoldHighlight,
                        )
                        Button(
                            onClick = { onRequireMinVersionCode(BuildConfig.VERSION_CODE) },
                            enabled = !isUpdating,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldBright,
                                contentColor = Color.Black,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("owner_require_update_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${stringResource(R.string.owner_panel_update_send_cta)} (v${BuildConfig.VERSION_CODE}+)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            )
                        }
                        if (minRequiredVersionCode > 1) {
                            OutlinedButton(
                                onClick = { onRequireMinVersionCode(1) },
                                enabled = !isUpdating,
                                border = BorderStroke(1.dp, Color(0xFF4B5563)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("owner_clear_update_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.owner_panel_update_clear_cta),
                                    color = Color(0xFFE5E7EB),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }

                if (isUpdating) {
                    LinearProgressIndicator(
                        color = GoldBright,
                        trackColor = Color(0xFF2D2D2D),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Text(
                    text = "Remote App Control (Server Synced)",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = Color(0xFF9CA3AF),
                )

                if (!feedbackMessage.isNullOrBlank()) {
                    Surface(
                        color = Color(0xFF1F2937),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_panel_feedback"),
                    ) {
                        Text(
                            text = feedbackMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldHighlight,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("owner_panel_close_button"),
            ) {
                Text(
                    text = stringResource(R.string.player_close),
                    color = GoldHighlight,
                )
            }
        },
    )
}

/**
 * Full-screen blocker shown immediately when Firestore `app_settings/config.app_enabled == false`.
 * Back navigation is locked. Tapping the Logo OR Version 7 times opens PIN 8791 -> Owner Panel.
 */
@Composable
fun AppDisabledScreen(
    onOpenOwnerPinPrompt: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = true) {
        // Locked: do not allow navigating into the app or closing to bypass the kill switch
    }

    val logoSevenTap = rememberSevenTapHandler(onUnlocked = onOpenOwnerPinPrompt)
    val versionSevenTap = rememberSevenTapHandler(onUnlocked = onOpenOwnerPinPrompt)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
            .testTag("app_disabled_screen"),
    ) {
        Card(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
            border = BorderStroke(2.dp, Color(0xFFEF4444)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                BrandLogoBadge(
                    size = 86.dp,
                    borderWidth = 3.dp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = logoSevenTap,
                        )
                        .testTag("app_disabled_logo_trigger"),
                )

                Text(
                    text = stringResource(R.string.app_disabled_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("app_disabled_title"),
                )

                Text(
                    text = stringResource(R.string.app_disabled_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD1D5DB),
                    textAlign = TextAlign.Center,
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .minimumInteractiveComponentSize()
                .heightIn(min = 48.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = versionSevenTap,
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("app_disabled_version_trigger"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Version ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF6B7280),
            )
        }
    }
}

/**
 * Full-screen forced update screen shown when the installed versionCode is below
 * Firestore `app_settings/config.min_version_code`.
 */
@Composable
fun AppUpdateRequiredScreen(
    onOpenOwnerPinPrompt: () -> Unit,
    onUpdateClick: () -> Unit,
    modifier: Modifier = Modifier,
    currentVersionName: String = BuildConfig.VERSION_NAME,
) {
    BackHandler(enabled = true) {
        // Locked: require updating to the latest official APK release
    }

    val logoSevenTap = rememberSevenTapHandler(onUnlocked = onOpenOwnerPinPrompt)
    val versionSevenTap = rememberSevenTapHandler(onUnlocked = onOpenOwnerPinPrompt)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
            .testTag("app_update_required_screen"),
    ) {
        Card(
            modifier = Modifier
                .align(Alignment.Center)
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
                BrandLogoBadge(
                    size = 86.dp,
                    borderWidth = 3.dp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = logoSevenTap,
                        )
                        .testTag("app_update_logo_trigger"),
                )

                Text(
                    text = stringResource(R.string.app_update_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = GoldHighlight,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("app_update_title"),
                )

                Text(
                    text = stringResource(R.string.app_update_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFE5E7EB),
                    textAlign = TextAlign.Center,
                )

                Surface(
                    color = Color(0xFF1F1F1F),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF374151)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.app_update_install_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD1D5DB),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp),
                    )
                }

                Button(
                    onClick = onUpdateClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldBright,
                        contentColor = Color.Black,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("app_update_now_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.app_update_cta),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .minimumInteractiveComponentSize()
                .heightIn(min = 48.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = versionSevenTap,
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("app_update_version_trigger"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Version $currentVersionName",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF6B7280),
            )
        }
    }
}
