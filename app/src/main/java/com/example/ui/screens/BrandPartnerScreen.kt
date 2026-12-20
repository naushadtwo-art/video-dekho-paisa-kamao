package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ShareAndInstallHelper
import com.example.ui.components.MalikContactBar
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight

private enum class BrandPackage(
    val title: String,
    val detail: String,
    val ratePerDay: Int,
    val badge: String,
) {
    SMALL("Chhota Ad", "30 Second", 499, "STARTER"),
    LARGE("Bada Ad", "Video Ke Beech Me", 1999, "MOST POPULAR"),
    SPONSOR("Full Sponsor", "Pure Din App Pe Aapka Naam", 9999, "PREMIUM BRAND"),
}

/**
 * Executive Brand Partner & Sponsorship Rate Card page:
 * - Audience metrics & All-India reach
 * - 3 Rate Card tiers (₹499 / ₹1999 / ₹9999 per day)
 * - 1-click WhatsApp (8791502271) & Email contact
 * - Brand Inquiry Form (Brand ka Naam, Mobile Number, Kitne Din) -> instant WhatsApp + Malik Control queue
 */
@Composable
fun BrandPartnerScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSubmitAdToServer: (companyName: String, contactNumber: String, planLabel: String, tagline: String, utrNumber: String) -> Unit = { _, _, _, _, _ -> },
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var selectedPkg by rememberSaveable { mutableStateOf(BrandPackage.LARGE) }
    var brandName by rememberSaveable { mutableStateOf("") }
    var mobileNumber by rememberSaveable { mutableStateOf("") }
    var daysText by rememberSaveable { mutableStateOf("7") }
    var formError by rememberSaveable { mutableStateOf<String?>(null) }
    var sentSuccess by rememberSaveable { mutableStateOf(false) }

    val parsedDays = (daysText.toIntOrNull() ?: 1).coerceIn(1, 365)
    val totalEstimate = parsedDays * selectedPkg.ratePerDay

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("brand_partner_screen"),
    ) {
        // Executive Black & Gold Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("brand_partner_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = Color.White,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.brand_page_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = GoldHighlight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.brand_page_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFE5E7EB),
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
                    .testTag("brand_partner_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Hero Pitch Card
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
                                        colors = listOf(Color(0xFF332600), Color(0xFF0E0E0E)),
                                    ),
                                )
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(GoldBright),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BusinessCenter,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(32.dp),
                                )
                            }

                            Surface(color = Color(0xFF25D366), shape = RoundedCornerShape(50)) {
                                Text(
                                    text = stringResource(R.string.real_badge_100_percent),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.Black,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }

                            Text(
                                text = stringResource(R.string.brand_home_cta),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                            )

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                BrandPitchPointRow(
                                    icon = Icons.Rounded.Groups,
                                    text = stringResource(R.string.brand_point_1),
                                )
                                BrandPitchPointRow(
                                    icon = Icons.Rounded.Public,
                                    text = stringResource(R.string.brand_point_2),
                                )
                                BrandPitchPointRow(
                                    icon = Icons.Rounded.PlayCircle,
                                    text = stringResource(R.string.brand_point_3),
                                )
                            }
                        }
                    }
                }

                // 3-Tier Executive Rate Card
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.brand_rate_heading),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                        BrandPackage.entries.forEach { pkg ->
                            BrandRateCardRow(
                                pkg = pkg,
                                selected = selectedPkg == pkg,
                                onClick = {
                                    selectedPkg = pkg
                                    sentSuccess = false
                                },
                            )
                        }
                    }
                }

                // 1-Click Direct Brand Contact Buttons (WhatsApp + Email)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val msg = "Namaste, main ek Bade Brand ki taraf se baat kar raha hu. Package: ${selectedPkg.title} (₹${selectedPkg.ratePerDay}/Din) - $parsedDays Din (Total ₹$totalEstimate)."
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
                                .testTag("brand_btn_whatsapp"),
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
                                text = "  ${stringResource(R.string.brand_btn_whatsapp)}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val ok = ShareAndInstallHelper.openOwnerEmail(
                                    context = context,
                                    subject = "Brand Ad Inquiry: ${selectedPkg.title} ($parsedDays Din)",
                                    body = "Namaste Malik,\nMujhe '${selectedPkg.title} (₹${selectedPkg.ratePerDay}/Din)' $parsedDays din ke liye chahiye.\nTotal Estimate: ₹$totalEstimate\n\nBrand ka Naam: ${brandName.trim()}\nMobile Number: ${mobileNumber.trim()}",
                                )
                                if (!ok) {
                                    onShowMessage("Email app nahi mila. Email: ${ShareAndInstallHelper.OWNER_EMAIL}")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("brand_btn_email"),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, Color.White),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = null,
                                tint = GoldHighlight,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "  ${stringResource(R.string.brand_btn_email)} (${ShareAndInstallHelper.OWNER_EMAIL})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Brand Inquiry Form -> Instant WhatsApp + MALIK KA CONTROL queue
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("brand_inquiry_form_card"),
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.brand_form_title),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = GoldHighlight,
                                )
                                Surface(color = GoldBright, shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = "₹$totalEstimate",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.Black,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = brandName,
                                onValueChange = { brandName = it; formError = null; sentSuccess = false },
                                label = { Text(stringResource(R.string.brand_form_name_label)) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("brand_form_name_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = brandFieldColors(),
                            )

                            OutlinedTextField(
                                value = mobileNumber,
                                onValueChange = { input ->
                                    mobileNumber = input.filter { it.isDigit() || it == '+' }.take(14)
                                    formError = null
                                    sentSuccess = false
                                },
                                label = { Text(stringResource(R.string.brand_form_phone_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("brand_form_phone_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = brandFieldColors(),
                            )

                            OutlinedTextField(
                                value = daysText,
                                onValueChange = { input ->
                                    daysText = input.filter(Char::isDigit).take(3)
                                    formError = null
                                    sentSuccess = false
                                },
                                label = { Text(stringResource(R.string.brand_form_days_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("brand_form_days_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = brandFieldColors(),
                            )

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = Color(0xFF1F1600),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.5f)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${selectedPkg.title} × $parsedDays Din",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "Total: ₹$totalEstimate",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = GoldHighlight,
                                    )
                                }
                            }

                            if (formError != null) {
                                Text(
                                    text = formError!!,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFFCA5A5),
                                )
                            }

                            if (sentSuccess) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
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
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF4ADE80),
                                        )
                                        Text(
                                            text = "Brand request Malik ke WhatsApp (8791502271) aur MALIK KA CONTROL panel me bhej di gayi!",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    val name = brandName.trim()
                                    val phoneDigits = mobileNumber.filter(Char::isDigit)
                                    when {
                                        name.length < 2 -> formError = "Kripya Brand ka Naam likhein."
                                        phoneDigits.length < 10 -> formError = "Sahi 10-digit Mobile Number daalein."
                                        daysText.toIntOrNull() == null || parsedDays < 1 ->
                                            formError = "Kitne din ad chalana hai (1 se 365) daalein."
                                        else -> {
                                            formError = null
                                            val planLabel = "${selectedPkg.title} - ₹${selectedPkg.ratePerDay}/Din ($parsedDays Din)"
                                            onSubmitAdToServer(
                                                name,
                                                mobileNumber.trim(),
                                                planLabel,
                                                "BRAND: ${selectedPkg.detail} • Total ₹$totalEstimate",
                                                "",
                                            )
                                            ShareAndInstallHelper.sendBrandInquiryWhatsApp(
                                                context = context,
                                                brandName = name,
                                                mobileNumber = mobileNumber.trim(),
                                                planLabel = "${selectedPkg.title} (${selectedPkg.detail})",
                                                days = parsedDays,
                                                totalRupees = totalEstimate,
                                            )
                                            sentSuccess = true
                                            onShowMessage("Brand request turant WhatsApp (8791502271) par khul gayi!")
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("brand_form_submit_button"),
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
                                    text = "  ${stringResource(R.string.brand_form_submit)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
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
private fun BrandPitchPointRow(
    icon: ImageVector,
    text: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(GoldBright.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = GoldHighlight,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BrandRateCardRow(
    pkg: BrandPackage,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("brand_rate_${pkg.name.lowercase()}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) Color(0xFF2B2100) else Color(0xFF141414),
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) GoldBright else Color(0xFF3F3F46),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = pkg.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                    )
                    Surface(
                        color = if (selected) GoldBright else Color(0xFF262626),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = pkg.badge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 9.sp,
                            ),
                            color = if (selected) Color.Black else GoldHighlight,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = pkg.detail,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = Color(0xFFD1D5DB),
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "₹${pkg.ratePerDay}",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = GoldHighlight,
                )
                Text(
                    text = "/ Din",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFD1D5DB),
                )
            }
        }
    }
}

@Composable
private fun brandFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = GoldBright,
    unfocusedBorderColor = Color(0xFF525252),
    focusedLabelColor = GoldHighlight,
    unfocusedLabelColor = Color(0xFFD1D5DB),
    cursorColor = GoldBright,
)
