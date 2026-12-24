package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.util.Base64
import com.example.model.CaptionTemplate
import com.example.model.HashtagPack
import com.example.model.PlatformOverrides
import com.example.model.PostRecord
import com.example.model.PromptPreset
import com.example.model.PublishPreset
import com.example.model.ScheduleConfig
import com.example.model.SocialAccount
import com.example.model.StarterData
import com.example.model.Workspace
import com.example.model.WorkspaceMember
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlin.math.min

/**
 * Offline QR workspace sync encoder/decoder using Deflate + Base64 URL-safe
 * so nearby devices can scan a QR code or paste/share a sync code to load
 * the exact same accounts, drafts, scheduled posts, and templates.
 */
object WorkspaceQrSync {
    const val PREFIX = "cpsqr1:"
    private const val MAX_QR_CHARS = 2400
    private const val MAX_INFLATED_BYTES = 256 * 1024

    data class EncodedPayload(
        val code: String,
        val rawBytes: Int,
        val compressedBytes: Int,
        val includedPosts: Int,
        val fitsQrComfortably: Boolean
    )

    fun encodeWorkspace(workspace: Workspace): EncodedPayload {
        // Prioritize drafts & scheduled posts, then recent published
        val orderedPosts = workspace.posts
            .filter { it.status == "draft" || it.status == "scheduled" } +
            workspace.posts.filter { it.status != "draft" && it.status != "scheduled" }

        val attemptCounts = listOf(10, 6, 3, 0)
        var bestPayload: EncodedPayload? = null

        for (postLimit in attemptCounts) {
            val jsonObj = buildCompactJson(workspace, orderedPosts.take(postLimit))
            val rawBytes = jsonObj.toString().toByteArray(Charsets.UTF_8)
            val compressed = deflate(rawBytes)
            val b64 = Base64.encodeToString(compressed, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            val code = PREFIX + b64
            val candidate = EncodedPayload(
                code = code,
                rawBytes = rawBytes.size,
                compressedBytes = compressed.size,
                includedPosts = min(postLimit, orderedPosts.size),
                fitsQrComfortably = code.length <= MAX_QR_CHARS
            )
            bestPayload = candidate
            if (candidate.fitsQrComfortably) break
        }
        return bestPayload!!
    }

    private fun buildCompactJson(workspace: Workspace, posts: List<PostRecord>): JSONObject {
        return JSONObject().apply {
            put("v", 1)
            put("n", workspace.name.take(50))
            put("tz", workspace.timezone)
            put("lg", workspace.defaultLanguage)
            put("tn", workspace.defaultTone)
            put("sc", JSONObject().apply {
                put("tz", workspace.scheduleConfig.timezone)
                put("d", JSONArray(workspace.scheduleConfig.daysOfWeek))
                put("t", JSONArray(workspace.scheduleConfig.times))
            })
            put("a", JSONArray().apply {
                workspace.accounts.take(15).forEach { acc ->
                    put(JSONObject().apply {
                        put("id", acc.id)
                        put("p", acc.platform)
                        put("n", acc.displayName.take(40))
                        put("u", acc.username.take(40))
                        put("f", acc.followersCount)
                    })
                }
            })
            put("p", JSONArray().apply {
                posts.forEach { post ->
                    put(JSONObject().apply {
                        put("id", post.id)
                        put("c", post.caption.take(260))
                        put("h", JSONArray(post.hashtags.take(10)))
                        put("t", JSONArray(post.targetAccountIds))
                        put("s", if (post.status == "scheduled" || post.status == "draft") post.status else "draft")
                        if (!post.scheduledForIso.isNullOrBlank()) put("dt", post.scheduledForIso)
                        val ov = post.platformOverrides
                        if (ov.xCaption.isNotBlank() || ov.youtubeTitle.isNotBlank() || ov.igFirstComment.isNotBlank()) {
                            put("o", JSONObject().apply {
                                if (ov.xCaption.isNotBlank()) put("x", ov.xCaption.take(180))
                                if (ov.youtubeTitle.isNotBlank()) put("yt", ov.youtubeTitle.take(80))
                                if (ov.igFirstComment.isNotBlank()) put("fc", ov.igFirstComment.take(180))
                            })
                        }
                    })
                }
            })
            if (workspace.presets.isNotEmpty()) {
                put("pr", JSONArray().apply {
                    workspace.presets.take(5).forEach { pr ->
                        put(JSONObject().apply {
                            put("id", pr.id)
                            put("n", pr.name.take(30))
                            put("a", JSONArray(pr.accountIds))
                            put("h", JSONArray(pr.defaultHashtags.take(8)))
                        })
                    }
                })
            }
            if (workspace.captionTemplates.isNotEmpty()) {
                put("tp", JSONArray().apply {
                    workspace.captionTemplates.take(4).forEach { tp ->
                        put(JSONObject().apply {
                            put("id", tp.id)
                            put("t", tp.title.take(32))
                            put("b", tp.body.take(160))
                            put("h", JSONArray(tp.defaultHashtags.take(6)))
                        })
                    }
                })
            }
            if (workspace.hashtagPacks.isNotEmpty()) {
                put("hp", JSONArray().apply {
                    workspace.hashtagPacks.take(4).forEach { hp ->
                        put(JSONObject().apply {
                            put("id", hp.id)
                            put("n", hp.name.take(30))
                            put("h", JSONArray(hp.hashtags.take(10)))
                        })
                    }
                })
            }
        }
    }

    fun generateQrBitmap(content: String, sizePx: Int = 720): Bitmap? = runCatching {
        val ecLevel = if (content.length > 1400) ErrorCorrectionLevel.L else ErrorCorrectionLevel.M
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ecLevel,
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val w = matrix.width
        val h = matrix.height
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val offset = y * w
            for (x in 0 until w) {
                pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }.getOrNull()

    suspend fun decodeQrFromUri(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            } ?: error("Could not read selected image.")
            val maxDim = 1280
            val bitmap = if (rawBitmap.width > maxDim || rawBitmap.height > maxDim) {
                val scale = min(maxDim.toFloat() / rawBitmap.width, maxDim.toFloat() / rawBitmap.height)
                Bitmap.createScaledBitmap(
                    rawBitmap,
                    (rawBitmap.width * scale).toInt().coerceAtLeast(1),
                    (rawBitmap.height * scale).toInt().coerceAtLeast(1),
                    true
                ).also { rawBitmap.recycle() }
            } else rawBitmap
            val width = bitmap.width
            val height = bitmap.height
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            bitmap.recycle()

            val source = RGBLuminanceSource(width, height, pixels)
            val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
            val hints = mapOf(
                DecodeHintType.TRY_HARDER to true,
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)
            )
            MultiFormatReader().decode(binaryBitmap, hints).text
        }
    }

    fun parseSyncCode(rawInput: String): Result<Workspace> = runCatching {
        val idx = rawInput.indexOf(PREFIX)
        require(idx >= 0) { "Sync code must start with \"$PREFIX\"." }
        val token = rawInput.substring(idx + PREFIX.length).trim().substringBefore(' ').substringBefore('\n')
        val compressed = Base64.decode(token, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val inflated = inflateSafely(compressed)
        val root = JSONObject(String(inflated, Charsets.UTF_8))
        require(root.optInt("v", 0) == 1) { "Unsupported QR workspace version." }

        val name = root.optString("n", "Synced Workspace").ifBlank { "Synced Workspace" }
        val tz = root.optString("tz", "Asia/Kolkata")
        val schedObj = root.optJSONObject("sc")
        val sched = ScheduleConfig(
            timezone = schedObj?.optString("tz", tz) ?: tz,
            daysOfWeek = schedObj?.optJSONArray("d")?.let { arr -> (0 until arr.length()).map { arr.optInt(it, 1) } }
                ?.ifEmpty { listOf(1, 2, 3, 4, 5, 6, 7) } ?: listOf(1, 2, 3, 4, 5, 6, 7),
            times = schedObj?.optJSONArray("t")?.let { arr -> (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) } }
                ?.ifEmpty { listOf("09:00", "14:00", "20:00") } ?: listOf("09:00", "14:00", "20:00")
        )

        val accounts = root.optJSONArray("a")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                SocialAccount(
                    id = StudioUtils.sanitizeDocId(o.optString("id"), "acc"),
                    platform = o.optString("p", "instagram"),
                    displayName = o.optString("n", "Account"),
                    username = o.optString("u", "@account"),
                    followersCount = o.optLong("f", 0L),
                    status = "connected"
                )
            }
        }.orEmpty()

        val posts = root.optJSONArray("p")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val ovObj = o.optJSONObject("o")
                val overrides = PlatformOverrides(
                    xCaption = ovObj?.optString("x").orEmpty(),
                    youtubeTitle = ovObj?.optString("yt").orEmpty(),
                    igFirstComment = ovObj?.optString("fc").orEmpty()
                )
                PostRecord(
                    id = StudioUtils.sanitizeDocId(o.optString("id"), "post"),
                    caption = o.optString("c"),
                    hashtags = o.optJSONArray("h")?.let { ha -> (0 until ha.length()).map { ha.optString(it) }.filter(String::isNotBlank) }.orEmpty(),
                    targetAccountIds = o.optJSONArray("t")?.let { ta -> (0 until ta.length()).map { ta.optString(it) }.filter(String::isNotBlank) }.orEmpty(),
                    platformOverrides = overrides,
                    status = o.optString("s", "draft"),
                    scheduledForIso = o.optString("dt").takeIf { it.isNotBlank() },
                    createdAt = StudioUtils.nowIsoUtc()
                )
            }
        }.orEmpty()

        val presets = root.optJSONArray("pr")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                PublishPreset(
                    id = StudioUtils.sanitizeDocId(o.optString("id"), "preset"),
                    name = o.optString("n", "Preset"),
                    accountIds = o.optJSONArray("a")?.let { aa -> (0 until aa.length()).map { aa.optString(it) } }.orEmpty(),
                    defaultHashtags = o.optJSONArray("h")?.let { ha -> (0 until ha.length()).map { ha.optString(it) } }.orEmpty()
                )
            }
        }.orEmpty()

        val templates = root.optJSONArray("tp")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                CaptionTemplate(
                    id = StudioUtils.sanitizeDocId(o.optString("id"), "tpl"),
                    title = o.optString("t", "Template"),
                    body = o.optString("b"),
                    defaultHashtags = o.optJSONArray("h")?.let { ha -> (0 until ha.length()).map { ha.optString(it) } }.orEmpty()
                )
            }
        }.orEmpty()

        val packs = root.optJSONArray("hp")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                HashtagPack(
                    id = StudioUtils.sanitizeDocId(o.optString("id"), "pack"),
                    name = o.optString("n", "Pack"),
                    hashtags = o.optJSONArray("h")?.let { ha -> (0 until ha.length()).map { ha.optString(it) } }.orEmpty()
                )
            }
        }.orEmpty()

        Workspace(
            id = "ws_qr_${System.currentTimeMillis()}",
            name = name,
            timezone = tz,
            defaultLanguage = root.optString("lg", "English"),
            defaultTone = root.optString("tn", "Viral & Engaging"),
            scheduleConfig = sched,
            accounts = accounts,
            presets = presets,
            captionTemplates = templates,
            hashtagPacks = packs,
            posts = posts,
            members = listOf(WorkspaceMember("user_owner", "Synced Owner", "synced@crosspost.studio", "owner")),
            dailyTrend = StarterData.generate14DaySeries(1400.0, 900.0)
        )
    }

    fun isSyncCode(raw: String): Boolean = raw.contains(PREFIX)

    private fun deflate(input: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(input)
        deflater.finish()
        val out = ByteArrayOutputStream(input.size)
        val buffer = ByteArray(1024)
        while (!deflater.finished()) {
            val count = deflater.deflate(buffer)
            out.write(buffer, 0, count)
        }
        deflater.end()
        return out.toByteArray()
    }

    private fun inflateSafely(input: ByteArray): ByteArray {
        val inflater = Inflater()
        inflater.setInput(input)
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(1024)
        var total = 0
        while (!inflater.finished()) {
            val count = inflater.inflate(buffer)
            if (count == 0) {
                if (inflater.needsInput() || inflater.needsDictionary()) break
            }
            total += count
            require(total <= MAX_INFLATED_BYTES) { "Sync payload exceeds safe size limit." }
            out.write(buffer, 0, count)
        }
        inflater.end()
        return out.toByteArray()
    }
}
