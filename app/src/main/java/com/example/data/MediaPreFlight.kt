package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * On-device Media Pre-Flight Pipeline:
 * Auto-converts PNG/WebP images onto a white background JPEG in app cache
 * and flags images outside Instagram's 4:5 (0.8) to 1.91:1 safe aspect ratio range.
 */
object MediaPreFlight {
    suspend fun processUri(context: Context, uri: Uri): Result<MediaItem> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri).orEmpty()
            val displayName = queryDisplayName(context, uri) ?: "media_${System.currentTimeMillis()}"
            val isVideo = mimeType.startsWith("video/")

            if (isVideo) {
                val size = queryFileSize(context, uri)
                return@runCatching MediaItem(
                    id = "media_${System.currentTimeMillis()}_${(100..999).random()}",
                    type = "video",
                    name = displayName,
                    mimeType = mimeType.ifBlank { "video/mp4" },
                    sizeBytes = size,
                    localUri = uri.toString(),
                    convertedToJpeg = false,
                    instagramAspectSafe = true
                )
            }

            // Decode bounds first for safe memory footprint
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            val origW = boundsOpts.outWidth.coerceAtLeast(1)
            val origH = boundsOpts.outHeight.coerceAtLeast(1)

            val maxDim = 1600
            var sampleSize = 1
            while (origW / sampleSize > maxDim * 2 || origH / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: error("Could not decode selected image.")

            val scale = min(1f, min(maxDim.toFloat() / rawBitmap.width, maxDim.toFloat() / rawBitmap.height))
            val targetW = (rawBitmap.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (rawBitmap.height * scale).roundToInt().coerceAtLeast(1)

            // Flatten alpha onto crisp white background for Instagram compatibility
            val flattened = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(flattened)
            canvas.drawColor(Color.WHITE)
            val scaled = if (targetW != rawBitmap.width || targetH != rawBitmap.height) {
                Bitmap.createScaledBitmap(rawBitmap, targetW, targetH, true)
            } else rawBitmap
            canvas.drawBitmap(scaled, 0f, 0f, null)

            val cacheDir = File(context.cacheDir, "preflight_media").apply { mkdirs() }
            val cleanBase = displayName.substringBeforeLast('.').replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val outFile = File(cacheDir, "${cleanBase}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                flattened.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }

            if (scaled !== rawBitmap) scaled.recycle()
            rawBitmap.recycle()
            flattened.recycle()

            val ratio = targetW.toFloat() / targetH.toFloat()
            val igSafe = ratio in 0.8f..1.91f
            val converted = !mimeType.equals("image/jpeg", ignoreCase = true)

            MediaItem(
                id = "media_${System.currentTimeMillis()}_${(100..999).random()}",
                type = "image",
                name = "${cleanBase}.jpg",
                mimeType = "image/jpeg",
                sizeBytes = outFile.length(),
                width = targetW,
                height = targetH,
                localUri = Uri.fromFile(outFile).toString(),
                convertedToJpeg = converted,
                instagramAspectSafe = igSafe
            )
        }
    }

    enum class FitMode { CENTER_CROP, WHITE_FIT }

    enum class AspectPreset(val label: String, val ratio: Float) {
        SQUARE("1:1 Square", 1.0f),
        PORTRAIT("4:5 Portrait", 0.8f),
        LANDSCAPE("16:9 Wide", 16f / 9f)
    }

    suspend fun transformAspectRatio(
        context: Context,
        item: MediaItem,
        preset: AspectPreset,
        fitMode: FitMode
    ): Result<MediaItem> = withContext(Dispatchers.IO) {
        runCatching {
            require(item.type == "image") { "Aspect presets apply to images only." }
            val uri = Uri.parse(item.localUri)
            val src = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            } ?: error("Could not read image for resizing.")

            val baseLong = 1280
            val (outW, outH) = when {
                preset.ratio >= 1f -> baseLong to (baseLong / preset.ratio).roundToInt().coerceAtLeast(1)
                else -> (baseLong * preset.ratio).roundToInt().coerceAtLeast(1) to baseLong
            }

            val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            canvas.drawColor(Color.WHITE)

            if (fitMode == FitMode.CENTER_CROP) {
                val srcRatio = src.width.toFloat() / src.height.toFloat()
                val cropRect = if (srcRatio > preset.ratio) {
                    val cropW = (src.height * preset.ratio).roundToInt()
                    val left = (src.width - cropW) / 2
                    android.graphics.Rect(left, 0, left + cropW, src.height)
                } else {
                    val cropH = (src.width / preset.ratio).roundToInt()
                    val top = (src.height - cropH) / 2
                    android.graphics.Rect(0, top, src.width, top + cropH)
                }
                val dstRect = android.graphics.Rect(0, 0, outW, outH)
                canvas.drawBitmap(src, cropRect, dstRect, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
            } else {
                val scale = min(outW.toFloat() / src.width, outH.toFloat() / src.height)
                val drawW = (src.width * scale).roundToInt()
                val drawH = (src.height * scale).roundToInt()
                val left = (outW - drawW) / 2
                val top = (outH - drawH) / 2
                val dstRect = android.graphics.Rect(left, top, left + drawW, top + drawH)
                canvas.drawBitmap(src, null, dstRect, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
            }

            val cacheDir = File(context.cacheDir, "preflight_media").apply { mkdirs() }
            val cleanBase = item.name.substringBeforeLast('.').replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val suffix = "${preset.label.substringBefore(' ').replace(':', 'x')}_${fitMode.name.lowercase()}"
            val outFile = File(cacheDir, "${cleanBase}_${suffix}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                output.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            src.recycle()
            output.recycle()

            val ratio = outW.toFloat() / outH.toFloat()
            item.copy(
                name = "${cleanBase}_$suffix.jpg",
                width = outW,
                height = outH,
                sizeBytes = outFile.length(),
                localUri = Uri.fromFile(outFile).toString(),
                convertedToJpeg = true,
                instagramAspectSafe = ratio in 0.8f..1.91f
            )
        }
    }

    enum class WatermarkPosition(val label: String) {
        BOTTOM_RIGHT("Bottom Right"),
        BOTTOM_LEFT("Bottom Left"),
        TOP_RIGHT("Top Right"),
        TOP_LEFT("Top Left")
    }

    suspend fun applyWatermark(
        context: Context,
        item: MediaItem,
        text: String,
        position: WatermarkPosition = WatermarkPosition.BOTTOM_RIGHT
    ): Result<MediaItem> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanText = text.trim()
            require(cleanText.isNotEmpty()) { "Enter watermark text first." }
            require(item.type == "image") { "Watermarks apply to images only." }
            val uri = Uri.parse(item.localUri)
            val src = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            } ?: error("Could not read image for watermark.")

            val output = src.copy(Bitmap.Config.ARGB_8888, true)
            src.recycle()
            val canvas = Canvas(output)
            val textSize = (min(output.width, output.height) * 0.042f).coerceIn(18f, 64f)

            val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                this.textSize = textSize
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
            }
            val padH = textSize * 0.65f
            val padV = textSize * 0.35f
            val margin = textSize * 0.85f
            val textWidth = textPaint.measureText(cleanText)
            val fm = textPaint.fontMetrics
            val boxW = textWidth + padH * 2f
            val boxH = (fm.descent - fm.ascent) + padV * 2f

            val left = when (position) {
                WatermarkPosition.BOTTOM_LEFT, WatermarkPosition.TOP_LEFT -> margin
                WatermarkPosition.BOTTOM_RIGHT, WatermarkPosition.TOP_RIGHT -> (output.width - boxW - margin).coerceAtLeast(margin)
            }
            val top = when (position) {
                WatermarkPosition.TOP_LEFT, WatermarkPosition.TOP_RIGHT -> margin
                WatermarkPosition.BOTTOM_LEFT, WatermarkPosition.BOTTOM_RIGHT -> (output.height - boxH - margin).coerceAtLeast(margin)
            }

            val bgPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(175, 23, 23, 23)
            }
            val rect = android.graphics.RectF(left, top, left + boxW, top + boxH)
            canvas.drawRoundRect(rect, boxH / 2f, boxH / 2f, bgPaint)
            canvas.drawText(cleanText, left + padH, top + padV - fm.ascent, textPaint)

            val cacheDir = File(context.cacheDir, "preflight_media").apply { mkdirs() }
            val cleanBase = item.name.substringBeforeLast('.').replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val outFile = File(cacheDir, "${cleanBase}_wm_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                output.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            output.recycle()

            item.copy(
                name = "${cleanBase}_wm.jpg",
                sizeBytes = outFile.length(),
                localUri = Uri.fromFile(outFile).toString(),
                convertedToJpeg = true
            )
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    private fun queryFileSize(context: Context, uri: Uri): Long = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getLong(0) else 0L
        } ?: 0L
    }.getOrDefault(0L)
}
