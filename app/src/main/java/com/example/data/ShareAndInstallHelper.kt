package com.example.data

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import java.io.File
import java.io.FileOutputStream

object ShareAndInstallHelper {

    const val APP_SHARE_BASE_URL =
        "https://github.com/naushadtwo-art/video-dekho-paisa-kamao/releases/download/v1.0/app-debug.apk"
    const val OWNER_CONTACT_NUMBER = "8791502271"
    const val OWNER_EMAIL = "naushadtwo@gmail.com"

    fun buildReferralLink(referralCode: String): String = APP_SHARE_BASE_URL

    fun buildShareMessage(referralCode: String): String =
        "Video Dekho Paisa Kamao app download karo \uD83D\uDC47\n" +
            "$APP_SHARE_BASE_URL\n" +
            "Link dabao, download hoga, phir Install dabao. Agar Allow wala button aaye to use chalu karke peeche aana, phir Install dabana."

    fun buildPublishedShareMessage(referralCode: String): String =
        buildShareMessage(referralCode)

    fun openAppDownloadLink(context: Context): Boolean {
        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(APP_SHARE_BASE_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(viewIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun sharePublishedAppAll(context: Context, referralCode: String): Boolean {
        val message = buildPublishedShareMessage(referralCode)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "REAL APP HAI, 100% REAL LOG DEKHTE HAIN - Video Dekho Paisa Kamao")
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(sendIntent, "SHARE - WhatsApp, Facebook, Instagram, YouTube").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Opens WhatsApp directly so user can send to any contact or group in 1 tap.
     * Falls back to Android system share sheet if WhatsApp is not installed.
     */
    fun shareToWhatsApp(context: Context, referralCode: String): Boolean {
        val message = buildShareMessage(referralCode)
        val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            setPackage("com.whatsapp")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(whatsappIntent)
            true
        } catch (_: ActivityNotFoundException) {
            shareToAllApps(context, referralCode)
        } catch (_: Exception) {
            shareToAllApps(context, referralCode)
        }
    }

    /**
     * Opens Android's share sheet with WhatsApp, Facebook, Instagram, Telegram, etc.
     */
    fun shareToAllApps(context: Context, referralCode: String): Boolean {
        val message = buildShareMessage(referralCode)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Video Dekho Paisa Kamao App")
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(sendIntent, "App Share Karo - WhatsApp, Facebook, Instagram").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Shares a specific video using the Android share sheet (WhatsApp, Instagram, etc.).
     */
    fun shareVideo(
        context: Context,
        videoTitle: String,
        videoUrl: String,
        referralCode: String,
    ): Boolean {
        val message = buildString {
            append("Ye mast Video dekho: $videoTitle\n")
            if (videoUrl.isNotBlank()) append("$videoUrl\n")
            append(buildShareMessage(referralCode))
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, videoTitle)
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(sendIntent, "Video Share Karo").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Opens a direct WhatsApp chat with the owner (8791502271) with a prefilled message.
     * Falls back to browser wa.me link if the WhatsApp package is unavailable.
     */
    fun openWhatsAppChat(
        context: Context,
        phone10Digits: String = OWNER_CONTACT_NUMBER,
        message: String = "Namaste, mujhe Video Dekho Paisa Kamao app me apni Company ka Ad lagwana hai.",
    ): Boolean {
        val cleanDigits = phone10Digits.filter { it.isDigit() }.takeLast(10)
        val uri = Uri.parse("https://wa.me/91$cleanDigits?text=${Uri.encode(message)}")
        val whatsappIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.whatsapp")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(whatsappIntent)
            true
        } catch (_: Exception) {
            try {
                val browserIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(browserIntent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    /**
     * Opens the user's email app prefilled to contact the owner for Brand Sponsorship.
     */
    fun openOwnerEmail(
        context: Context,
        subject: String = "Brand Ad Inquiry - Video Dekho Paisa Kamao",
        body: String = "Namaste,\nMujhe 'Video Dekho Paisa Kamao' app me apni Brand ka Ad chalwana hai.\n\nBrand ka Naam:\nMobile Number:\nPlan (Chhota Ad ₹499 / Bada Ad ₹1999 / Full Sponsor ₹9999):\nKitne Din:",
    ): Boolean {
        val uri = Uri.parse(
            "mailto:$OWNER_EMAIL?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}",
        )
        val emailIntent = Intent(Intent.ACTION_SENDTO, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(emailIntent)
            true
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent.createChooser(emailIntent, "Email bhejein ($OWNER_EMAIL)")
                        .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
                )
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    /**
     * Sends a professional Brand Ad inquiry directly to Malik's WhatsApp (8791502271).
     */
    fun sendBrandInquiryWhatsApp(
        context: Context,
        brandName: String,
        mobileNumber: String,
        planLabel: String,
        days: Int,
        totalRupees: Int,
    ): Boolean {
        val message = buildString {
            append("BADE BRAND AD REQUEST - Video Dekho Paisa Kamao\n")
            append("Brand ka Naam: ${brandName.trim()}\n")
            append("Mobile Number: ${mobileNumber.trim()}\n")
            append("Package: $planLabel\n")
            append("Kitne Din: $days Din\n")
            append("Total Estimate: ₹$totalRupees")
        }
        return openWhatsAppChat(context, OWNER_CONTACT_NUMBER, message)
    }

    fun buildBrandAdsTrailerInquiryMessage(
        name: String,
        mobileNumber: String,
        companyName: String,
        adType: String,
        messageText: String,
        utrNumber: String = "",
    ): String = buildString {
        append("Brand Ads & Trailers Inquiry - Video Dekho Paisa Kamao\n")
        append("Naam: ${name.trim()}\n")
        append("Mobile Number: ${mobileNumber.trim()}\n")
        append("Company ka Naam: ${companyName.trim()}\n")
        append("Ad / Trailer / Video: ${adType.trim()}\n")
        if (messageText.trim().isNotEmpty()) {
            append("Message: ${messageText.trim()}\n")
        }
        if (utrNumber.trim().isNotEmpty()) {
            append("UTR Number: ${utrNumber.trim().uppercase()}")
        }
    }.trimEnd()

    fun sendBrandAdsTrailerInquiryWhatsApp(
        context: Context,
        name: String,
        mobileNumber: String,
        companyName: String,
        adType: String,
        messageText: String,
        utrNumber: String = "",
    ): Boolean {
        val message = buildBrandAdsTrailerInquiryMessage(
            name = name,
            mobileNumber = mobileNumber,
            companyName = companyName,
            adType = adType,
            messageText = messageText,
            utrNumber = utrNumber,
        )
        return openWhatsAppChat(context, OWNER_CONTACT_NUMBER, message)
    }

    /**
     * Step 2 (NO payment / NO UPI / NO UTR): Builds review request message sent to Owner.
     */
    fun buildAdReviewRequestMessage(
        sourceLabel: String,
        name: String,
        mobileNumber: String,
        companyName: String,
        adType: String,
        messageText: String,
        mediaSummary: String = "",
    ): String = buildString {
        append("$sourceLabel - Content Review Request\n")
        append("Naam: ${name.trim()}\n")
        append("Mobile Number: ${mobileNumber.trim()}\n")
        append("Company ka Naam: ${companyName.trim()}\n")
        append("Ad / Trailer / Video: ${adType.trim()}\n")
        if (messageText.trim().isNotEmpty()) {
            append("Message: ${messageText.trim()}\n")
        }
        if (mediaSummary.trim().isNotEmpty()) {
            append("Media: ${mediaSummary.trim()}\n")
        }
        append("Status: Pehle check karein — approval ke baad hi payment karunga.")
    }.trimEnd()

    fun sendAdReviewRequestWhatsApp(
        context: Context,
        sourceLabel: String,
        name: String,
        mobileNumber: String,
        companyName: String,
        adType: String,
        messageText: String,
        mediaUri: Uri? = null,
        isVideo: Boolean = false,
        mediaSummary: String = "",
    ): Boolean {
        val message = buildAdReviewRequestMessage(
            sourceLabel = sourceLabel,
            name = name,
            mobileNumber = mobileNumber,
            companyName = companyName,
            adType = adType,
            messageText = messageText,
            mediaSummary = mediaSummary,
        )
        if (mediaUri == null) {
            return openWhatsAppChat(context, OWNER_CONTACT_NUMBER, message)
        }
        val mimeType = if (isVideo) "video/*" else "image/*"
        val cleanDigits = OWNER_CONTACT_NUMBER.filter { it.isDigit() }.takeLast(10)
        val whatsappMediaIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, mediaUri)
            putExtra(Intent.EXTRA_TEXT, message)
            putExtra("jid", "91$cleanDigits@s.whatsapp.net")
            clipData = ClipData.newRawUri("ad_review_media", mediaUri)
            setPackage("com.whatsapp")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(whatsappMediaIntent)
            true
        } catch (_: Exception) {
            openWhatsAppChat(context, OWNER_CONTACT_NUMBER, message)
        }
    }

    /**
     * Step 5 (ONLY after Owner approved content): Sends plan + UTR to Owner for final approval.
     */
    fun buildAdPaymentUtrMessage(
        name: String,
        mobileNumber: String,
        companyName: String,
        adType: String,
        planLabel: String,
        utrNumber: String,
    ): String = buildString {
        append("Ad Payment & UTR Verification - Video Dekho Paisa Kamao\n")
        if (name.trim().isNotEmpty()) append("Naam: ${name.trim()}\n")
        append("Mobile Number: ${mobileNumber.trim()}\n")
        append("Company ka Naam: ${companyName.trim()}\n")
        if (adType.trim().isNotEmpty()) append("Ad / Trailer / Video: ${adType.trim()}\n")
        append("Plan: ${planLabel.trim()}\n")
        append("UTR Number: ${utrNumber.trim().uppercase()}\n")
        append("Status: Payment check karke final approval dein.")
    }.trimEnd()

    fun sendAdPaymentUtrWhatsApp(
        context: Context,
        name: String,
        mobileNumber: String,
        companyName: String,
        adType: String,
        planLabel: String,
        utrNumber: String,
    ): Boolean {
        val message = buildAdPaymentUtrMessage(
            name = name,
            mobileNumber = mobileNumber,
            companyName = companyName,
            adType = adType,
            planLabel = planLabel,
            utrNumber = utrNumber,
        )
        return openWhatsAppChat(context, OWNER_CONTACT_NUMBER, message)
    }

    /**
     * Opens the Android phone dialer prefilled with the owner's number.
     * Uses ACTION_DIAL so zero dangerous CALL_PHONE permission is needed.
     */
    fun dialOwnerNumber(
        context: Context,
        phone10Digits: String = OWNER_CONTACT_NUMBER,
    ): Boolean {
        val cleanDigits = phone10Digits.filter { it.isDigit() }.takeLast(10)
        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+91$cleanDigits")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(dialIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Opens WhatsApp chat with owner (8791502271) prefilled for sending a real user video.
     */
    fun sendOwnVideoWhatsApp(context: Context): Boolean {
        return openWhatsAppChat(
            context = context,
            phone10Digits = OWNER_CONTACT_NUMBER,
            message = "Namaste Owner, main apni asli Video 'Video Dekho Paisa Kamao' App me dalwane ke liye bhej raha hu. (Main abhi WhatsApp par video attach karke bhej raha hu.)",
        )
    }

    /**
     * Sends a user's APNI VIDEO LAGWAO request (and optional video picked via zero-permission picker)
     * directly to Malik's WhatsApp (8791502271).
     */
    fun sendVideoSubmissionWithMedia(
        context: Context,
        title: String,
        submitterName: String,
        submitterPhone: String,
        categoryLabel: String,
        videoUrl: String,
        mediaUri: Uri?,
    ): Boolean {
        val message = buildString {
            append("Nayi Video Upload Request - Video Dekho Paisa Kamao\n")
            append("Title: ${title.trim()}\n")
            append("Category: $categoryLabel\n")
            append("Naam: ${submitterName.trim()}\n")
            append("Mobile: ${submitterPhone.trim()}")
            if (videoUrl.isNotBlank()) append("\nLink: ${videoUrl.trim()}")
        }
        if (mediaUri == null) {
            return openWhatsAppChat(context, OWNER_CONTACT_NUMBER, message)
        }
        val cleanDigits = OWNER_CONTACT_NUMBER.filter { it.isDigit() }.takeLast(10)
        val waIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/*"
            putExtra(Intent.EXTRA_STREAM, mediaUri)
            putExtra(Intent.EXTRA_TEXT, message)
            putExtra("jid", "91$cleanDigits@s.whatsapp.net")
            clipData = ClipData.newRawUri("user_video", mediaUri)
            setPackage("com.whatsapp")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(waIntent)
            true
        } catch (_: Exception) {
            try {
                val fallback = Intent(Intent.ACTION_SEND).apply {
                    type = "video/*"
                    putExtra(Intent.EXTRA_STREAM, mediaUri)
                    putExtra(Intent.EXTRA_TEXT, message)
                    clipData = ClipData.newRawUri("user_video", mediaUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    Intent.createChooser(fallback, "Video bhejein")
                        .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
                )
                true
            } catch (_: Exception) {
                openWhatsAppChat(context, OWNER_CONTACT_NUMBER, message)
            }
        }
    }

    /**
     * Safely opens a real http/https URL (e.g. YouTube/Drive/MP4 video or real Company Ad link).
     */
    fun openExternalLink(context: Context, rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return false
        val normalized = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Sends Company Ad inquiry details (and optional ad photo from Photo Picker)
     * directly to the owner's WhatsApp (8791502271), falling back to the share sheet.
     */
    fun sendAdInquiryWithPhoto(
        context: Context,
        companyName: String,
        contactNumber: String,
        planLabel: String,
        photoUri: Uri?,
    ): Boolean {
        val message = buildString {
            append("Naya Company Ad Request - Video Dekho Paisa Kamao\n")
            append("Plan: $planLabel\n")
            append("Company ka Naam: ${companyName.trim()}\n")
            append("Mobile Number: ${contactNumber.trim()}")
        }
        if (photoUri == null) {
            return openWhatsAppChat(context, OWNER_CONTACT_NUMBER, message)
        }
        return sendAdInquiryWithMedia(context, companyName, contactNumber, planLabel, photoUri, isVideo = false)
    }

    /**
     * Sends Company Ad inquiry details along with an optional Ad photo OR video
     * directly to Malik's WhatsApp (8791502271), falling back to Android share sheet.
     */
    fun sendAdInquiryWithMedia(
        context: Context,
        companyName: String,
        contactNumber: String,
        planLabel: String,
        mediaUri: Uri?,
        isVideo: Boolean,
        adOwnerTypeLabel: String = "",
        utrNumber: String = "",
    ): Boolean {
        val message = buildString {
            append("Naya Ad Request - Video Dekho Paisa Kamao\n")
            if (adOwnerTypeLabel.isNotBlank()) {
                append("Type: $adOwnerTypeLabel\n")
            }
            append("Ad kitne din / Paisa: $planLabel\n")
            append("Ad wale ka Naam: ${companyName.trim()}\n")
            append("Mobile Number: ${contactNumber.trim()}")
            if (utrNumber.isNotBlank()) {
                append("\nUTR Number: ${utrNumber.trim()}")
            }
            if (mediaUri != null) {
                append("\nMedia: ${if (isVideo) "Video" else "Photo"}")
            }
        }
        if (mediaUri == null) {
            return openWhatsAppChat(context, OWNER_CONTACT_NUMBER, message)
        }
        val mimeType = if (isVideo) "video/*" else "image/*"
        val cleanDigits = OWNER_CONTACT_NUMBER.filter { it.isDigit() }.takeLast(10)
        val whatsappMediaIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, mediaUri)
            putExtra(Intent.EXTRA_TEXT, message)
            putExtra("jid", "91$cleanDigits@s.whatsapp.net")
            clipData = ClipData.newRawUri("ad_media", mediaUri)
            setPackage("com.whatsapp")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(whatsappMediaIntent)
            true
        } catch (_: Exception) {
            try {
                val fallback = Intent(Intent.ACTION_SEND).apply {
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, mediaUri)
                    putExtra(Intent.EXTRA_TEXT, message)
                    clipData = ClipData.newRawUri("ad_media", mediaUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(fallback, "Ad Form aur Video/Photo bhejein").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
                true
            } catch (_: Exception) {
                openWhatsAppChat(context, OWNER_CONTACT_NUMBER, message)
            }
        }
    }

    /**
     * Requests Android to pin an "Add to Home Screen" shortcut for the app.
     */
    fun requestAddToHomeScreen(context: Context): String {
        return try {
            if (ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                val launchIntent = Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_MAIN
                    addCategory(Intent.CATEGORY_LAUNCHER)
                }
                val shortcut = ShortcutInfoCompat.Builder(context, "vdpk_home_shortcut")
                    .setShortLabel("Video Dekho Paisa Kamao")
                    .setLongLabel("Video Dekho Paisa Kamao")
                    .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
                    .setIntent(launchIntent)
                    .build()
                ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
                "Home Screen pe 'Video Dekho Paisa Kamao' icon install ho raha hai!"
            } else {
                "Home Screen pe jodne ke liye browser menu se 'Add to Home screen' chunein."
            }
        } catch (_: Exception) {
            "Home Screen pe jodne ke liye browser menu se 'Add to Home screen' chunein."
        }
    }

    /**
     * Generates a crisp 3-step install guide PDF ("App Kaise Install Kare - 3 Step me")
     * and opens the Android share sheet so it can be sent on WhatsApp/Facebook/Instagram.
     */
    fun generateAndShareInstallPdf(context: Context, referralCode: String): Boolean {
        return try {
            val dir = File(context.cacheDir, "install_guide").apply { mkdirs() }
            val pdfFile = File(dir, "Video_Dekho_Paisa_Kamao_Install_Guide.pdf")

            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = document.startPage(pageInfo)
            drawInstallGuideOnCanvas(
                canvas = page.canvas,
                width = 595f,
                height = 842f,
                referralLink = buildReferralLink(referralCode),
            )
            document.finishPage(page)

            FileOutputStream(pdfFile).use { out ->
                document.writeTo(out)
            }
            document.close()

            shareFile(context, pdfFile, "application/pdf", "3-Step Install Guide PDF bhejein")
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Generates a shareable PNG photo ("App Kaise Install Kare - 3 Step me")
     * and opens the Android share sheet so it can be forwarded in WhatsApp groups/contacts.
     */
    fun generateAndShareInstallPhoto(context: Context, referralCode: String): Boolean {
        return try {
            val dir = File(context.cacheDir, "install_guide").apply { mkdirs() }
            val imgFile = File(dir, "Video_Dekho_Paisa_Kamao_Install_Guide.png")

            val width = 1080
            val height = 1480
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawInstallGuideOnCanvas(
                canvas = canvas,
                width = width.toFloat(),
                height = height.toFloat(),
                referralLink = buildReferralLink(referralCode),
            )

            FileOutputStream(imgFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            bitmap.recycle()

            shareFile(context, imgFile, "image/png", "3-Step Install Guide Photo bhejein")
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "App Kaise Install Kare - 3 Step me! Video Dekho Paisa Kamao App",
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun drawInstallGuideOnCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        referralLink: String,
    ) {
        val scale = width / 595f

        // Pure black high-contrast background
        canvas.drawColor(Color.BLACK)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBBF24")
            style = Paint.Style.STROKE
            strokeWidth = 6f * scale
        }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#161616")
            style = Paint.Style.FILL
        }
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBBF24")
            style = Paint.Style.FILL
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 28f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDE047")
            textSize = 19f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val stepTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val stepBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E5E7EB")
            textSize = 14f * scale
        }
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 22f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D1D5DB")
            textSize = 12f * scale
            textAlign = Paint.Align.CENTER
        }

        // Frame
        val pad = 26f * scale
        canvas.drawRoundRect(
            RectF(pad, pad, width - pad, height - pad),
            24f * scale,
            24f * scale,
            borderPaint,
        )

        // Header
        canvas.drawText("Video Dekho Paisa Kamao", width / 2f, 96f * scale, titlePaint)
        canvas.drawText("App Kaise Install Kare - 3 Step me", width / 2f, 134f * scale, subPaint)

        // Divider pill
        canvas.drawRoundRect(
            RectF(width * 0.25f, 158f * scale, width * 0.75f, 166f * scale),
            6f * scale,
            6f * scale,
            goldPaint,
        )

        val steps = listOf(
            Triple(
                "1",
                "Link Kholen ya Install Dabayen",
                "WhatsApp par bheje gaye Link ko kholen ya Home pe 'APP INSTALL KARO' dabayen.",
            ),
            Triple(
                "2",
                "Add to Home Screen Chunein",
                "Browser ya phone popup me 'Add to Home screen / Install' par click karke confirm karein.",
            ),
            Triple(
                "3",
                "App Kholen aur Coin Kamayen",
                "Home Screen icon se app kholen, 30s Company Ad aur Videos dekh kar Coin kamayen!",
            ),
        )

        var topY = 212f * scale
        val boxHeight = 126f * scale
        val gap = 24f * scale
        for ((num, heading, body) in steps) {
            val rect = RectF(46f * scale, topY, width - 46f * scale, topY + boxHeight)
            canvas.drawRoundRect(rect, 18f * scale, 18f * scale, cardPaint)
            canvas.drawRoundRect(rect, 18f * scale, 18f * scale, Paint(borderPaint).apply { strokeWidth = 2f * scale })

            val cx = 94f * scale
            val cy = topY + boxHeight / 2f
            canvas.drawCircle(cx, cy, 24f * scale, goldPaint)
            canvas.drawText(num, cx, cy + 8f * scale, numPaint)

            canvas.drawText(heading, 134f * scale, topY + 46f * scale, stepTitlePaint)

            // Wrap body into two lines if needed
            val words = body.split(" ")
            var line1 = ""
            var line2 = ""
            for (w in words) {
                if ((line1 + " " + w).trim().length <= 40) {
                    line1 = (line1 + " " + w).trim()
                } else {
                    line2 = (line2 + " " + w).trim()
                }
            }
            canvas.drawText(line1, 134f * scale, topY + 76f * scale, stepBodyPaint)
            if (line2.isNotEmpty()) {
                canvas.drawText(line2, 134f * scale, topY + 98f * scale, stepBodyPaint)
            }

            topY += boxHeight + gap
        }

        // Referral reward callout box
        val refBoxTop = topY + 12f * scale
        val refRect = RectF(46f * scale, refBoxTop, width - 46f * scale, refBoxTop + 98f * scale)
        canvas.drawRoundRect(refRect, 18f * scale, 18f * scale, goldPaint)
        canvas.drawText(
            "DOST KO SHARE KARO!",
            width / 2f,
            refBoxTop + 40f * scale,
            Paint(numPaint).apply { textSize = 18f * scale },
        )
        canvas.drawText(
            "Dost ko share karo, coin kamao",
            width / 2f,
            refBoxTop + 70f * scale,
            Paint(numPaint).apply {
                textSize = 13f * scale
                typeface = Typeface.DEFAULT
            },
        )

        // Footer link
        canvas.drawText("Download / Open Link:", width / 2f, height - 74f * scale, footerPaint)
        canvas.drawText(
            referralLink.take(66),
            width / 2f,
            height - 52f * scale,
            Paint(subPaint).apply { textSize = 11.5f * scale },
        )
    }
}
