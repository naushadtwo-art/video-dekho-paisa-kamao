package com.example.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

enum class SocialPlatform(
    val label: String,
    val buttonLabel: String,
    val packageName: String,
    val brandColorHex: Long,
    val contentOnBrand: Long,
) {
    WHATSAPP(
        label = "WhatsApp",
        buttonLabel = "WhatsApp Pe Bhejo",
        packageName = "com.whatsapp",
        brandColorHex = 0xFF25D366,
        contentOnBrand = 0xFF000000,
    ),
    FACEBOOK(
        label = "Facebook",
        buttonLabel = "Facebook Pe Daalo",
        packageName = "com.facebook.katana",
        brandColorHex = 0xFF1877F2,
        contentOnBrand = 0xFFFFFFFF,
    ),
    INSTAGRAM(
        label = "Instagram",
        buttonLabel = "Instagram Pe Daalo",
        packageName = "com.instagram.android",
        brandColorHex = 0xFFE1306C,
        contentOnBrand = 0xFFFFFFFF,
    ),
    YOUTUBE(
        label = "YouTube",
        buttonLabel = "YouTube Pe Daalo",
        packageName = "com.google.android.youtube",
        brandColorHex = 0xFFFF0000,
        contentOnBrand = 0xFFFFFFFF,
    ),
}

object PromoMediaGenerator {

    private const val DOWNLOAD_CTA = "Video Dekho Paisa Kamao App Download Karo"
    private const val VIDEO_WIDTH = 540
    private const val VIDEO_HEIGHT = 960
    private const val VIDEO_FPS = 10
    private const val VIDEO_DURATION_SECONDS = 30
    private const val TOTAL_FRAMES = VIDEO_FPS * VIDEO_DURATION_SECONDS

    fun buildPromoShareText(referralCode: String): String {
        val appLink = ShareAndInstallHelper.buildReferralLink(referralCode)
        return buildString {
            append("Video Dekho Paisa Kamao!\n")
            append("Video Dekho, Ad Dekho, Roz Paisa Kamao!\n")
            append("Abhi Download Karo!\n")
            append("$DOWNLOAD_CTA: $appLink\n")
            append("REAL APP HAI, 100% REAL LOG DEKHTE HAIN\n")
            append("WhatsApp Contact: ${ShareAndInstallHelper.OWNER_CONTACT_NUMBER}")
        }
    }

    fun buildVideoPlatformShareMessage(
        videoTitle: String,
        videoUrl: String,
        referralCode: String,
    ): String {
        val appLink = ShareAndInstallHelper.buildReferralLink(referralCode)
        return buildString {
            append("Ye Video dekho: $videoTitle\n")
            if (videoUrl.isNotBlank()) append("$videoUrl\n")
            append("$DOWNLOAD_CTA\n")
            append(appLink)
        }
    }

    fun copyAppLinkToClipboard(context: Context, referralCode: String): String {
        val appLink = ShareAndInstallHelper.buildReferralLink(referralCode)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(
            ClipData.newPlainText("Video Dekho Paisa Kamao Link", appLink),
        )
        return appLink
    }

    fun shareVideoToPlatform(
        context: Context,
        platform: SocialPlatform,
        videoTitle: String,
        videoUrl: String,
        referralCode: String,
    ): Boolean {
        val message = buildVideoPlatformShareMessage(videoTitle, videoUrl, referralCode)
        val appLink = ShareAndInstallHelper.buildReferralLink(referralCode)
        return launchPlatformShare(
            context = context,
            platform = platform,
            message = message,
            subject = videoTitle,
            shareUrl = appLink,
            videoUrl = videoUrl,
        )
    }

    fun shareAppToPlatform(
        context: Context,
        platform: SocialPlatform,
        referralCode: String,
    ): Boolean {
        val message = buildPromoShareText(referralCode)
        val appLink = ShareAndInstallHelper.buildReferralLink(referralCode)
        return launchPlatformShare(
            context = context,
            platform = platform,
            message = message,
            subject = "Video Dekho Paisa Kamao!",
            shareUrl = appLink,
            videoUrl = "",
        )
    }

    private fun launchPlatformShare(
        context: Context,
        platform: SocialPlatform,
        message: String,
        subject: String,
        shareUrl: String,
        videoUrl: String,
    ): Boolean {
        // Copy message so Instagram / YouTube captions always have the link ready to paste
        if (platform == SocialPlatform.INSTAGRAM || platform == SocialPlatform.YOUTUBE) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Video Paisa Share", message))
        }

        // First try direct platform package Intent
        val directIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, message)
            setPackage(platform.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(directIntent)
            return true
        } catch (_: Exception) {
            // Fall through to platform-specific web/chooser fallbacks
        }

        // Platform-specific fallbacks when native app is unavailable
        when (platform) {
            SocialPlatform.WHATSAPP -> {
                val waUrl = "https://wa.me/?text=${Uri.encode(message)}"
                if (tryOpenUrl(context, waUrl)) return true
            }

            SocialPlatform.FACEBOOK -> {
                val fbUrl = "https://www.facebook.com/sharer/sharer.php?u=${Uri.encode(shareUrl)}&quote=${Uri.encode(message)}"
                if (tryOpenUrl(context, fbUrl)) return true
            }

            SocialPlatform.YOUTUBE -> {
                val targetUrl = if (videoUrl.startsWith("http", ignoreCase = true)) {
                    videoUrl
                } else {
                    "https://www.youtube.com"
                }
                if (tryOpenUrl(context, targetUrl)) return true
            }

            SocialPlatform.INSTAGRAM -> {
                if (tryOpenUrl(context, "https://www.instagram.com/")) return true
            }
        }

        // Final safe fallback: Android system share sheet
        return try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, message)
            }
            val chooser = Intent.createChooser(sendIntent, platform.buttonLabel).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun tryOpenUrl(context: Context, url: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareSavedMedia(
        context: Context,
        mediaUri: Uri,
        mimeType: String,
        referralCode: String,
        chooserTitle: String,
    ): Boolean {
        return try {
            val message = buildPromoShareText(referralCode)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, mediaUri)
                putExtra(Intent.EXTRA_TEXT, message)
                clipData = ClipData.newRawUri("promo_media", mediaUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Generates a high-resolution vertical 1080x1920 promotion poster PNG and saves it to
     * Pictures/VideoDekhoPaisaKamao using zero-permission MediaStore (API 29+) or FileProvider cache.
     */
    suspend fun savePromoPhotoToGallery(
        context: Context,
        referralCode: String,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val width = 1080
            val height = 1920
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawPromoPosterOnCanvas(
                canvas = canvas,
                width = width.toFloat(),
                height = height.toFloat(),
                referralLink = ShareAndInstallHelper.buildReferralLink(referralCode),
            )

            val fileName = "Video_Dekho_Paisa_Kamao_Promo_${System.currentTimeMillis()}.png"
            val resultUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/VideoDekhoPaisaKamao")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Gallery me photo save nahi ho paya.")
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                } ?: error("Output stream khul nahi paya.")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } else {
                val dir = File(context.cacheDir, "promo").apply { mkdirs() }
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
            bitmap.recycle()
            resultUri
        }
    }

    /**
     * Generates a real 30-second vertical H.264 MP4 promotion video (540x960 @ 10fps)
     * featuring the 3 animated promo slides and saves it to Movies/VideoDekhoPaisaKamao
     * using zero-permission MediaStore (API 29+) or FileProvider cache.
     */
    suspend fun generateAndSavePromoVideoMp4(
        context: Context,
        referralCode: String,
        onProgress: (Float) -> Unit = {},
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val promoDir = File(context.cacheDir, "promo").apply { mkdirs() }
            val tempMp4 = File(promoDir, "promo_30s_${System.currentTimeMillis()}.mp4")
            val referralLink = ShareAndInstallHelper.buildReferralLink(referralCode)

            encodePromoMp4ToFile(
                outputFile = tempMp4,
                referralLink = referralLink,
                onProgress = onProgress,
            )

            val displayName = "Video_Dekho_Paisa_Kamao_30s_${System.currentTimeMillis()}.mp4"
            val resultUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/VideoDekhoPaisaKamao")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Gallery me video save nahi ho paya.")
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(tempMp4).use { input ->
                        input.copyTo(out)
                    }
                } ?: error("Video stream khul nahi paya.")
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                tempMp4.delete()
                uri
            } else {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempMp4)
            }
            onProgress(1f)
            resultUri
        }
    }

    private fun encodePromoMp4ToFile(
        outputFile: File,
        referralLink: String,
        onProgress: (Float) -> Unit,
    ) {
        val mime = MediaFormat.MIMETYPE_VIDEO_AVC
        val format = MediaFormat.createVideoFormat(mime, VIDEO_WIDTH, VIDEO_HEIGHT).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 1_200_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, VIDEO_FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
        }

        val encoder = MediaCodec.createEncoderByType(mime)
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1
        val bufferInfo = MediaCodec.BufferInfo()

        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) {
                    encoder.signalEndOfInputStream()
                }
                while (true) {
                    val outIndex = encoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }

                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = muxer.addTrack(encoder.outputFormat)
                                muxer.start()
                                muxerStarted = true
                            }
                        }

                        outIndex >= 0 -> {
                            val encodedData = encoder.getOutputBuffer(outIndex)
                            if (encodedData != null && bufferInfo.size > 0 && muxerStarted) {
                                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                    encodedData.position(bufferInfo.offset)
                                    encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                    muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                                }
                            }
                            encoder.releaseOutputBuffer(outIndex, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                break
                            }
                        }
                    }
                }
            }

            for (frameIndex in 0 until TOTAL_FRAMES) {
                val progress = frameIndex.toFloat() / TOTAL_FRAMES.toFloat()
                val second = frameIndex / VIDEO_FPS
                val canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    inputSurface.lockHardwareCanvas()
                } else {
                    inputSurface.lockCanvas(null)
                }
                try {
                    drawPromoVideoFrame(
                        canvas = canvas,
                        width = VIDEO_WIDTH.toFloat(),
                        height = VIDEO_HEIGHT.toFloat(),
                        second = second,
                        progress = progress,
                        referralLink = referralLink,
                    )
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }
                drainEncoder(endOfStream = false)
                if (frameIndex % VIDEO_FPS == 0) {
                    onProgress(progress)
                }
            }

            drainEncoder(endOfStream = true)
            inputSurface.release()
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }
    }

    private fun drawPromoVideoFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        second: Int,
        progress: Float,
        referralLink: String,
    ) {
        val scale = width / 540f
        val bgColors = when {
            second < 10 -> intArrayOf(Color.parseColor("#0B0B0B"), Color.parseColor("#2A1E00"))
            second < 20 -> intArrayOf(Color.parseColor("#091B12"), Color.parseColor("#0B0B0B"))
            else -> intArrayOf(Color.parseColor("#1D1400"), Color.parseColor("#050505"))
        }
        val bgPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, width, height, bgColors, null, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBBF24")
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBBF24")
            style = Paint.Style.STROKE
            strokeWidth = 6f * scale
        }
        val emeraldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#25D366")
            style = Paint.Style.FILL
        }

        // Outer frame
        val pad = 24f * scale
        canvas.drawRoundRect(
            RectF(pad, pad, width - pad, height - pad),
            30f * scale,
            30f * scale,
            borderPaint,
        )

        // Top badge
        val badgeRect = RectF(72f * scale, 70f * scale, width - 72f * scale, 122f * scale)
        canvas.drawRoundRect(badgeRect, 26f * scale, 26f * scale, goldPaint)
        canvas.drawText(
            "REAL APP HAI • 100% REAL",
            width / 2f,
            104f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 20f * scale
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            },
        )

        // Pulsing center emblem
        val pulse = 1f + 0.06f * kotlin.math.sin(progress * 30f * Math.PI).toFloat()
        val cyIcon = 290f * scale
        canvas.drawCircle(width / 2f, cyIcon, 78f * scale * pulse, Paint(goldPaint).apply { alpha = 55 })
        canvas.drawCircle(width / 2f, cyIcon, 58f * scale, goldPaint)
        canvas.drawText(
            "▶",
            width / 2f + 4f * scale,
            cyIcon + 18f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 52f * scale
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            },
        )

        // Main slide slogan (exact user text)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDE047")
            textSize = 26f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        when {
            second < 10 -> {
                canvas.drawText("Video Dekho", width / 2f, 452f * scale, titlePaint)
                canvas.drawText("Paisa Kamao!", width / 2f, 506f * scale, titlePaint)
                canvas.drawText("Gaane • Natak • Comedy", width / 2f, 566f * scale, subPaint)
            }

            second < 20 -> {
                canvas.drawText("Video Dekho,", width / 2f, 434f * scale, titlePaint)
                canvas.drawText("Ad Dekho,", width / 2f, 488f * scale, titlePaint)
                canvas.drawText("Roz Paisa Kamao!", width / 2f, 542f * scale, Paint(titlePaint).apply { color = Color.parseColor("#86EFAC") })
                canvas.drawText("70% Malik • 30% Viewer Coin", width / 2f, 598f * scale, subPaint)
            }

            else -> {
                canvas.drawText("Abhi Download", width / 2f, 448f * scale, titlePaint)
                canvas.drawText("Karo!", width / 2f, 502f * scale, Paint(titlePaint).apply { color = Color.parseColor("#FBBF24") })
                canvas.drawText("500 Coin Bonus Offer!", width / 2f, 562f * scale, subPaint)
            }
        }

        // Bottom CTA button visual
        val ctaRect = RectF(56f * scale, 660f * scale, width - 56f * scale, 734f * scale)
        canvas.drawRoundRect(ctaRect, 20f * scale, 20f * scale, emeraldPaint)
        canvas.drawText(
            "Abhi Download Karo!",
            width / 2f,
            707f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 28f * scale
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            },
        )

        // Contact + link
        canvas.drawText(
            "WhatsApp: ${ShareAndInstallHelper.OWNER_CONTACT_NUMBER}",
            width / 2f,
            790f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 22f * scale
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            },
        )
        canvas.drawText(
            referralLink.take(44),
            width / 2f,
            828f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D1D5DB")
                textSize = 15f * scale
                textAlign = Paint.Align.CENTER
            },
        )

        // 30-second progress bar
        val barTop = 876f * scale
        val barLeft = 56f * scale
        val barRight = width - 56f * scale
        val barPaintBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3F3F46") }
        canvas.drawRoundRect(RectF(barLeft, barTop, barRight, barTop + 12f * scale), 6f * scale, 6f * scale, barPaintBg)
        val fillRight = barLeft + (barRight - barLeft) * progress.coerceIn(0.02f, 1f)
        canvas.drawRoundRect(RectF(barLeft, barTop, fillRight, barTop + 12f * scale), 6f * scale, 6f * scale, goldPaint)

        canvas.drawText(
            "${second}s / 30s • APP KI PROMOTION VIDEO",
            width / 2f,
            916f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E5E7EB")
                textSize = 15f * scale
                textAlign = Paint.Align.CENTER
            },
        )
    }

    private fun drawPromoPosterOnCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        referralLink: String,
    ) {
        val scale = width / 1080f
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f,
                0f,
                width,
                height,
                intArrayOf(Color.BLACK, Color.parseColor("#2B1F00"), Color.BLACK),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FBBF24") }
        val greenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#25D366") }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#18181B") }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBBF24")
            style = Paint.Style.STROKE
            strokeWidth = 10f * scale
        }

        val pad = 44f * scale
        canvas.drawRoundRect(RectF(pad, pad, width - pad, height - pad), 44f * scale, 44f * scale, borderPaint)

        // Badge
        canvas.drawRoundRect(RectF(120f * scale, 110f * scale, width - 120f * scale, 194f * scale), 42f * scale, 42f * scale, goldPaint)
        canvas.drawText(
            "REAL APP HAI, 100% REAL LOG DEKHTE HAIN",
            width / 2f,
            162f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 31f * scale
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            },
        )

        // Big Play emblem
        canvas.drawCircle(width / 2f, 390f * scale, 120f * scale, goldPaint)
        canvas.drawText(
            "▶",
            width / 2f + 10f * scale,
            428f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 112f * scale
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            },
        )

        // Main Headline
        canvas.drawText(
            "Video Dekho Paisa Kamao!",
            width / 2f,
            640f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 70f * scale
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            },
        )
        canvas.drawText(
            "Video Dekho, Ad Dekho, Roz Paisa Kamao!",
            width / 2f,
            728f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FDE047")
                textSize = 42f * scale
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            },
        )

        // Highlight points box
        val boxRect = RectF(92f * scale, 820f * scale, width - 92f * scale, 1250f * scale)
        canvas.drawRoundRect(boxRect, 36f * scale, 36f * scale, cardPaint)
        canvas.drawRoundRect(boxRect, 36f * scale, 36f * scale, Paint(borderPaint).apply { strokeWidth = 4f * scale })

        val bullets = listOf(
            "• Gaane, Natak, Comedy Real Videos",
            "• App Share Karne Pe +5 Coin",
            "• Dost Video Dekhe To +50 Coin",
            "• Sabse Zyada Jodne Pe 500 Coin Bonus!",
        )
        var y = 928f * scale
        val bulletPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 40f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        for (line in bullets) {
            canvas.drawText(line, 140f * scale, y, bulletPaint)
            y += 92f * scale
        }

        // Big green CTA
        canvas.drawRoundRect(RectF(110f * scale, 1340f * scale, width - 110f * scale, 1470f * scale), 30f * scale, 30f * scale, greenPaint)
        canvas.drawText(
            "Abhi Download Karo!",
            width / 2f,
            1422f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 54f * scale
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            },
        )

        // Footer contact & link
        canvas.drawText(
            "Malik WhatsApp: ${ShareAndInstallHelper.OWNER_CONTACT_NUMBER}",
            width / 2f,
            1595f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 42f * scale
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            },
        )
        canvas.drawText(
            "Facebook, Instagram, YouTube pe daalo, logo ko jodo!",
            width / 2f,
            1670f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#86EFAC")
                textSize = 32f * scale
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            },
        )
        canvas.drawText(
            referralLink.take(64),
            width / 2f,
            1750f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D1D5DB")
                textSize = 26f * scale
                textAlign = Paint.Align.CENTER
            },
        )
    }
}
