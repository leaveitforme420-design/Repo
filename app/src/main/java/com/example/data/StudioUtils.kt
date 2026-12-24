package com.example.data

import com.example.model.PostRecord
import com.example.model.PublishPreset
import com.example.model.ScheduleConfig
import com.example.model.SourceAccount
import com.example.model.Workspace
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object StudioUtils {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val workspaceAdapter = moshi.adapter(Workspace::class.java)

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    fun workspaceToJson(ws: Workspace): String = workspaceAdapter.toJson(ws)
    fun jsonToWorkspace(json: String): Workspace? = runCatching { workspaceAdapter.fromJson(json) }.getOrNull()

    fun formatNum(n: Long): String = when {
        n >= 1_000_000L -> String.format(Locale.US, "%.1fM", n / 1_000_000.0)
        n >= 1_000L -> String.format(Locale.US, "%.1fK", n / 1_000.0)
        else -> n.toString()
    }

    fun sanitizeDocId(rawId: String?, prefix: String = "item"): String {
        val trimmed = rawId?.trim().orEmpty()
        return if (trimmed.matches(Regex("^[a-zA-Z0-9_-]{1,128}$"))) {
            trimmed
        } else {
            "${prefix}_${System.currentTimeMillis()}_${(1000..9999).random()}"
        }
    }

    fun detectPlatform(url: String): String {
        val u = url.lowercase(Locale.ROOT)
        return when {
            "instagram.com" in u -> "instagram"
            "facebook.com" in u || "fb." in u -> "facebook"
            "x.com" in u || "twitter.com" in u -> "x"
            "youtube.com" in u || "youtu.be" in u -> "youtube"
            else -> "social"
        }
    }

    fun nowIsoUtc(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    fun parseIsoMillis(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm"
        )
        for (p in patterns) {
            try {
                val sdf = SimpleDateFormat(p, Locale.US)
                if (p.endsWith("'Z'")) sdf.timeZone = TimeZone.getTimeZone("UTC")
                return sdf.parse(iso)?.time
            } catch (_: Exception) {
            }
        }
        return null
    }

    fun formatDisplayDateTime(iso: String?, tzId: String = "Asia/Kolkata"): String {
        val millis = parseIsoMillis(iso) ?: return "Pending"
        val sdf = SimpleDateFormat("EEE, dd MMM • hh:mm a", Locale.getDefault())
        sdf.timeZone = TimeZone.getTimeZone(tzId)
        return sdf.format(Date(millis))
    }

    data class SlotResult(val iso: String, val localDisplay: String)

    fun computeNextAvailableSlot(config: ScheduleConfig, posts: List<PostRecord>): SlotResult? {
        val days = config.daysOfWeek.ifEmpty { listOf(1, 2, 3, 4, 5, 6, 7) }
        val times = config.times.ifEmpty { listOf("09:00", "14:00", "20:00") }.sorted()
        val tz = TimeZone.getTimeZone(config.timezone.ifBlank { "Asia/Kolkata" })

        val occupied = posts
            .filter { it.status == "scheduled" && !it.scheduledForIso.isNullOrBlank() }
            .mapNotNull { parseIsoMillis(it.scheduledForIso) }

        val nowMs = System.currentTimeMillis()
        val minAllowed = nowMs + 2 * 60_000L
        val clashMs = 5 * 60_000L

        val utcFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val localFmt = SimpleDateFormat("EEE, dd MMM • hh:mm a", Locale.getDefault()).apply {
            timeZone = tz
        }

        for (offset in 0..30) {
            val cal = Calendar.getInstance(tz)
            cal.add(Calendar.DAY_OF_YEAR, offset)
            val jsDay = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SUNDAY -> 7
                Calendar.MONDAY -> 1
                Calendar.TUESDAY -> 2
                Calendar.WEDNESDAY -> 3
                Calendar.THURSDAY -> 4
                Calendar.FRIDAY -> 5
                else -> 6
            }
            if (jsDay !in days) continue

            for (t in times) {
                val parts = t.split(":")
                if (parts.size != 2) continue
                val h = parts[0].toIntOrNull() ?: continue
                val m = parts[1].toIntOrNull() ?: continue
                val slot = cal.clone() as Calendar
                slot.set(Calendar.HOUR_OF_DAY, h)
                slot.set(Calendar.MINUTE, m)
                slot.set(Calendar.SECOND, 0)
                slot.set(Calendar.MILLISECOND, 0)

                val slotMs = slot.timeInMillis
                if (slotMs < minAllowed) continue
                if (occupied.any { abs(it - slotMs) < clashMs }) continue

                return SlotResult(
                    iso = utcFmt.format(Date(slotMs)),
                    localDisplay = "${localFmt.format(Date(slotMs))} (${config.timezone})"
                )
            }
        }
        return null
    }

    fun buildBackupJson(workspace: Workspace): String {
        val root = JSONObject()
        root.put("app", "CrossPost Studio")
        root.put("schemaVersion", "1.0")
        root.put("exportedAt", nowIsoUtc())
        root.put("securityNote", "OAuth access/refresh tokens are intentionally excluded from JSON exports.")

        val wsObj = JSONObject()
        wsObj.put("name", workspace.name)
        wsObj.put("timezone", workspace.timezone)
        wsObj.put("defaultLanguage", workspace.defaultLanguage)
        wsObj.put("defaultTone", workspace.defaultTone)
        root.put("workspace", wsObj)

        val schedAdapter = moshi.adapter(ScheduleConfig::class.java)
        root.put("scheduleConfig", JSONObject(schedAdapter.toJson(workspace.scheduleConfig)))

        val accountsArr = JSONArray()
        workspace.accounts.forEach { acc ->
            accountsArr.put(JSONObject().apply {
                put("id", acc.id)
                put("platform", acc.platform)
                put("displayName", acc.displayName)
                put("username", acc.username)
            })
        }
        root.put("connectedAccountsReference", accountsArr)

        val presetListType = Types.newParameterizedType(List::class.java, PublishPreset::class.java)
        val sourceListType = Types.newParameterizedType(List::class.java, SourceAccount::class.java)
        val postListType = Types.newParameterizedType(List::class.java, PostRecord::class.java)

        root.put("publishPresets", JSONArray(moshi.adapter<List<PublishPreset>>(presetListType).toJson(workspace.presets)))
        root.put("sourceAccounts", JSONArray(moshi.adapter<List<SourceAccount>>(sourceListType).toJson(workspace.sources)))
        root.put("posts", JSONArray(moshi.adapter<List<PostRecord>>(postListType).toJson(workspace.posts)))
        return root.toString(2)
    }

    data class ParsedBackup(
        val scheduleConfig: ScheduleConfig?,
        val presets: List<PublishPreset>,
        val sources: List<SourceAccount>,
        val posts: List<PostRecord>
    )

    fun parseAndValidateBackup(rawJson: String): Result<ParsedBackup> = runCatching {
        val root = JSONObject(rawJson)
        require(root.optString("app") == "CrossPost Studio" && root.optString("schemaVersion") == "1.0") {
            "File is not a valid CrossPost Studio v1.0 backup."
        }
        require(root.has("publishPresets") && root.has("posts")) {
            "Backup JSON is missing required arrays."
        }
        val presetListType = Types.newParameterizedType(List::class.java, PublishPreset::class.java)
        val sourceListType = Types.newParameterizedType(List::class.java, SourceAccount::class.java)
        val postListType = Types.newParameterizedType(List::class.java, PostRecord::class.java)

        val sched = root.optJSONObject("scheduleConfig")?.let {
            moshi.adapter(ScheduleConfig::class.java).fromJson(it.toString())
        }
        val presets = moshi.adapter<List<PublishPreset>>(presetListType)
            .fromJson(root.getJSONArray("publishPresets").toString()).orEmpty()
        val sources = root.optJSONArray("sourceAccounts")?.let {
            moshi.adapter<List<SourceAccount>>(sourceListType).fromJson(it.toString())
        }.orEmpty()
        val posts = moshi.adapter<List<PostRecord>>(postListType)
            .fromJson(root.getJSONArray("posts").toString()).orEmpty()

        ParsedBackup(sched, presets, sources, posts)
    }

    fun buildAnalyticsCsv(workspace: Workspace, days: Int, platformFilter: String): String {
        fun esc(s: String) = "\"${s.replace("\"", "\"\"").replace("\n", " ")}\""
        val sb = StringBuilder()
        sb.appendLine("CrossPost Studio Analytics Report")
        sb.appendLine("Workspace,${esc(workspace.name)}")
        sb.appendLine("Timeframe,Last $days Days")
        sb.appendLine("Platform Filter,${platformFilter.uppercase()}")
        sb.appendLine("Exported At,${nowIsoUtc()}")
        sb.appendLine()
        sb.appendLine("Date,Instagram Reach,Facebook Reach,X Reach,YouTube Reach,Total Reach,Views,Engagements")
        workspace.dailyTrend.takeLast(days).forEach { d ->
            val xr = d.xReach
            val yr = d.youtubeReach
            sb.appendLine("${d.date},${d.instagramReach},${d.facebookReach},$xr,$yr,${d.totalReach},${d.views},${d.engagements}")
        }
        sb.appendLine()
        sb.appendLine("Post Caption,Platform,Account,Reach,Views,Likes,Comments,Shares,Engagement Rate %")
        workspace.posts.filter { it.status == "published" || it.status == "partial_failed" }.forEach { p ->
            p.results.values
                .filter { it.status == "published" && (platformFilter == "all" || it.platform == platformFilter) }
                .forEach { r ->
                    val ins = r.insights
                    sb.appendLine(
                        "${esc(p.caption.take(120))},${r.platform},${esc(r.displayName)}," +
                            "${ins?.reach ?: 0},${ins?.views ?: 0},${ins?.likes ?: 0},${ins?.comments ?: 0},${ins?.shares ?: 0},${ins?.engagementRate ?: 0.0}"
                    )
                }
        }
        return sb.toString()
    }

    fun shareViaWhatsApp(context: android.content.Context, text: String, chooserTitle: String = "Share to WhatsApp") {
        val waIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_TEXT, text)
            setPackage("com.whatsapp")
        }
        try {
            context.startActivity(waIntent)
        } catch (_: Exception) {
            val fallback = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(android.content.Intent.EXTRA_TEXT, text)
            }
            context.startActivity(android.content.Intent.createChooser(fallback, chooserTitle))
        }
    }

    suspend fun testBackendHealth(baseUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = baseUrl.trim().trimEnd('/')
            val req = Request.Builder().url("$clean/health").get().build()
            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("HTTP ${res.code}")
                "Connected to Cloud Run backend at $clean!"
            }
        }
    }
}
