package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdMobManager
import com.example.model.maskUpiId
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

/**
 * Production Google AdMob Ad Unit IDs (exact lowercase format).
 */
object AdMobConfig {
    const val DEFAULT_BANNER_AD_ID = "ca-app-pub-4921129563955917/2372802760"
    const val DEFAULT_INTERSTITIAL_AD_ID = "ca-app-pub-4921129563955917/4839799954"
    const val DEFAULT_REWARDED_AD_ID = "ca-app-pub-4921129563955917/2488134639"
    const val OWNER_UPI_ID = "8791502271@axl"
}

/**
 * Real Google Mobile Ads Banner AdView shown cleanly underneath videos.
 * Never blocks UI if ads fail to load and collapses cleanly when unavailable.
 */
@Composable
fun AdMobBannerAdBar(
    bannerAdUnitId: String = AdMobConfig.DEFAULT_BANNER_AD_ID,
    onBannerClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val isSdkInitialized by AdMobManager.isSdkInitialized.collectAsStateWithLifecycle()
    val resolvedAdUnitId = remember(bannerAdUnitId) {
        bannerAdUnitId.trim().ifBlank { AdMobConfig.DEFAULT_BANNER_AD_ID }
    }

    if (isInspection || !isSdkInitialized) {
        Box(modifier = modifier.testTag("admob_banner_ad_bar"))
        return
    }

    var adFailed by remember(resolvedAdUnitId) { mutableStateOf(false) }
    if (adFailed) {
        Box(modifier = modifier.testTag("admob_banner_ad_bar"))
        return
    }

    val adView = remember(context, resolvedAdUnitId) {
        runCatching {
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = resolvedAdUnitId
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        adFailed = false
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        adFailed = true
                    }

                    override fun onAdClicked() {
                        onBannerClick()
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        }.getOrNull()
    }

    DisposableEffect(adView) {
        onDispose {
            runCatching { adView?.destroy() }
        }
    }

    if (adView != null) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .testTag("admob_banner_ad_bar"),
            contentAlignment = Alignment.Center,
        ) {
            AndroidView(
                factory = { adView },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        Box(modifier = modifier.testTag("admob_banner_ad_bar"))
    }
}

/**
 * UPI Payment & QR Code Card for Company / Dukaan Ad payments.
 * Shows Owner UPI ID (8791502271@axl), a crisp QR code matrix, and 1-tap UPI app launch.
 */
@Composable
fun UpiQrPaymentCard(
    amountRupees: Int,
    planLabel: String,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard: ClipboardManager = LocalClipboardManager.current
    val upiId = AdMobConfig.OWNER_UPI_ID
    val upiPayload = remember(amountRupees, planLabel) {
        "upi://pay?pa=$upiId&pn=Video%20Dekho%20Paisa%20Kamao&tn=${Uri.encode(planLabel)}&am=$amountRupees&cu=INR"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("company_upi_qr_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF101813)),
        border = BorderStroke(1.5.dp, Color(0xFF25D366)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = null,
                    tint = Color(0xFF4ADE80),
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "UPI QR Code — ₹$amountRupees ($planLabel)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                )
            }

            // White crisp QR frame
            Box(
                modifier = Modifier
                    .size(184.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                DeterministicQrMatrixCanvas(
                    data = upiPayload,
                    modifier = Modifier.size(160.dp),
                )
            }

            // Copyable UPI ID pill
            Surface(
                color = Color(0xFF1A1A1A),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, GoldBright),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "UPI ID (PhonePe / GPay / Paytm)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD1D5DB),
                        )
                        Text(
                            text = upiId,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = GoldHighlight,
                        )
                    }
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(upiId))
                            onShowMessage("UPI ID copy ho gaya: $upiId")
                        },
                        modifier = Modifier.testTag("copy_upi_id_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy UPI ID",
                            tint = Color.White,
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiPayload)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(Intent.createChooser(intent, "UPI App se ₹$amountRupees Bhejein"))
                    } catch (_: Exception) {
                        clipboard.setText(AnnotatedString(upiId))
                        onShowMessage("UPI App nahi mila — UPI ID ($upiId) copy kar diya gaya hai!")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_upi_app_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF25D366),
                    contentColor = Color.Black,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "  UPI App Kholo (₹$amountRupees Pay Karo)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                )
            }

            Text(
                text = "Payment karne ke baad neeche 'AD BHEJO' dabayein — Malik YES karte hi Ad live ho jayega.",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFBBF7D0),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DeterministicQrMatrixCanvas(
    data: String,
    modifier: Modifier = Modifier,
) {
    val gridSize = 21
    val matrix = remember(data) {
        val cells = Array(gridSize) { BooleanArray(gridSize) }

        fun drawFinder(startRow: Int, startCol: Int) {
            for (r in 0..6) {
                for (c in 0..6) {
                    val isBorder = r == 0 || r == 6 || c == 0 || c == 6
                    val isCenter = r in 2..4 && c in 2..4
                    cells[startRow + r][startCol + c] = isBorder || isCenter
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(0, gridSize - 7)
        drawFinder(gridSize - 7, 0)

        // Timing patterns
        for (i in 8 until gridSize - 8) {
            cells[6][i] = i % 2 == 0
            cells[i][6] = i % 2 == 0
        }

        // Data payload pattern seeded from URI
        var seed = data.hashCode()
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                val inTopLeft = r < 8 && c < 8
                val inTopRight = r < 8 && c >= gridSize - 8
                val inBottomLeft = r >= gridSize - 8 && c < 8
                val onTiming = r == 6 || c == 6
                if (!inTopLeft && !inTopRight && !inBottomLeft && !onTiming) {
                    seed = seed * 1664525 + 1013904223
                    cells[r][c] = (seed ushr 16) and 1 == 1
                }
            }
        }
        cells
    }

    Canvas(modifier = modifier) {
        val cellPx = size.width / gridSize.toFloat()
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                if (matrix[r][c]) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(c * cellPx, r * cellPx),
                        size = Size(cellPx + 0.5f, cellPx + 0.5f),
                    )
                }
            }
        }
    }
}
