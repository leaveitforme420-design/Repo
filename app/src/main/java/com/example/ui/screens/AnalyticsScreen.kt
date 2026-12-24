package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.ModeComment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StudioUtils
import com.example.model.DailyMetric
import com.example.model.Workspace
import com.example.ui.components.KpiCard
import com.example.ui.components.PlatformBadge
import com.example.ui.components.StudioCard
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.EmeraldText
import com.example.ui.theme.FbBlue
import com.example.ui.theme.FbBlueBorder
import com.example.ui.theme.IgPink
import com.example.ui.theme.IgPinkBorder
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderStrong
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkFaint
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioInkSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceAlt
import com.example.ui.theme.YtRed
import com.example.ui.theme.YtRedBorder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private data class LeaderboardRow(
    val rowKey: String,
    val caption: String,
    val platform: String,
    val displayName: String,
    val reach: Long,
    val views: Long,
    val likes: Long,
    val comments: Long,
    val shares: Long,
    val engagementRate: Double
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(
    workspace: Workspace,
    isReadOnly: Boolean,
    isSyncing: Boolean,
    onSyncInsights: () -> Unit,
    onShowMessage: (Boolean, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    var platformFilter by remember { mutableStateOf("all") }
    var timeframeDays by remember { mutableIntStateOf(14) }
    var sortField by remember { mutableStateOf("reach") }
    var sortDesc by remember { mutableStateOf(true) }
    var selectedChartIndex by remember(workspace.id, timeframeDays) { mutableStateOf<Int?>(null) }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val csv = StudioUtils.buildAnalyticsCsv(workspace, timeframeDays, platformFilter)
                context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
            }.onSuccess {
                onShowMessage(true, "Exported ${timeframeDays}-day analytics CSV report.")
            }.onFailure { err ->
                onShowMessage(false, "CSV export failed: ${err.message}")
            }
        }
    }

    val filteredAccounts = remember(workspace.accounts, platformFilter) {
        workspace.accounts.filter { acc ->
            platformFilter == "all" || acc.platform == platformFilter
        }
    }

    val trendData = remember(workspace.dailyTrend, timeframeDays) {
        workspace.dailyTrend.takeLast(timeframeDays)
    }

    val rows = remember(workspace.posts, platformFilter, sortField, sortDesc) {
        val out = mutableListOf<LeaderboardRow>()
        workspace.posts.forEach { p ->
            if (p.status == "published" || p.status == "partial_failed") {
                p.results.forEach { (accId, r) ->
                    if (r.status == "published" && (platformFilter == "all" || r.platform == platformFilter)) {
                        val ins = r.insights
                        out.add(
                            LeaderboardRow(
                                rowKey = "${p.id}_$accId",
                                caption = p.caption.ifBlank { "(No caption)" },
                                platform = r.platform,
                                displayName = r.displayName,
                                reach = ins?.reach ?: 0L,
                                views = ins?.views ?: 0L,
                                likes = ins?.likes ?: 0L,
                                comments = ins?.comments ?: 0L,
                                shares = ins?.shares ?: 0L,
                                engagementRate = ins?.engagementRate ?: 0.0
                            )
                        )
                    }
                }
            }
        }
        val selector: (LeaderboardRow) -> Double = {
            when (sortField) {
                "views" -> it.views.toDouble()
                "likes" -> it.likes.toDouble()
                "comments" -> it.comments.toDouble()
                "shares" -> it.shares.toDouble()
                "eng" -> it.engagementRate
                else -> it.reach.toDouble()
            }
        }
        if (sortDesc) out.sortedByDescending(selector) else out.sortedBy(selector)
    }

    val totalFollowers = filteredAccounts.sumOf { it.followersCount }
    val totalReach = rows.sumOf { it.reach }
    val totalLikes = rows.sumOf { it.likes }
    val totalComments = rows.sumOf { it.comments }
    val avgEng = if (rows.isEmpty()) 0.0 else rows.map { it.engagementRate }.average()

    val showIg = platformFilter == "all" || platformFilter == "instagram"
    val showFb = platformFilter == "all" || platformFilter == "facebook"
    val showX = platformFilter == "all" || platformFilter == "x"
    val showYt = platformFilter == "all" || platformFilter == "youtube"

    val breakdownStats = remember(rows) {
        listOf(
            PlatformBreakdownItem(
                label = "IG",
                likes = rows.filter { it.platform == "instagram" }.sumOf { it.likes },
                comments = rows.filter { it.platform == "instagram" }.sumOf { it.comments }
            ),
            PlatformBreakdownItem(
                label = "FB",
                likes = rows.filter { it.platform == "facebook" }.sumOf { it.likes },
                comments = rows.filter { it.platform == "facebook" }.sumOf { it.comments }
            ),
            PlatformBreakdownItem(
                label = "X",
                likes = rows.filter { it.platform == "x" }.sumOf { it.likes },
                comments = rows.filter { it.platform == "x" }.sumOf { it.comments }
            ),
            PlatformBreakdownItem(
                label = "YT",
                likes = rows.filter { it.platform == "youtube" }.sumOf { it.likes },
                comments = rows.filter { it.platform == "youtube" }.sumOf { it.comments }
            )
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Controls
        item {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.BarChart, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(6.dp))
                Text("Analytics & Insights", style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                "Cross-platform metrics across Instagram, Facebook, X & YouTube.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(10.dp))

            // Platform Filter Row
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(10.dp), color = StudioBorder.copy(alpha = 0.65f)) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        listOf(
                            "all" to "All",
                            "instagram" to "IG",
                            "facebook" to "FB",
                            "x" to "X",
                            "youtube" to "YT"
                        ).forEach { (id, lbl) ->
                            val sel = platformFilter == id
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = if (sel) StudioSurface else Color.Transparent,
                                modifier = Modifier
                                    .clickable { platformFilter = id }
                                    .testTag("analytics_platform_$id")
                            ) {
                                Text(
                                    lbl,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (sel) StudioInk else StudioInkMuted,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Timeframe Switcher (7D / 14D / 30D)
                Surface(shape = RoundedCornerShape(10.dp), color = StudioBorder.copy(alpha = 0.65f)) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        listOf(7, 14, 30).forEach { days ->
                            val sel = timeframeDays == days
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = if (sel) StudioInk else Color.Transparent,
                                modifier = Modifier
                                    .clickable { timeframeDays = days }
                                    .testTag("analytics_days_$days")
                            ) {
                                Text(
                                    "${days}D",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (sel) Color.White else StudioInkMuted,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSyncInsights,
                    enabled = !isSyncing && !isReadOnly,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioInk),
                    modifier = Modifier.testTag("sync_insights_button")
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                    }
                    Spacer(Modifier.width(5.dp))
                    Text(if (isSyncing) "Syncing..." else "Sync Now", fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = {
                        val slug = workspace.name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-")
                        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        csvExportLauncher.launch("crosspost-$slug-analytics-${timeframeDays}d-$date.csv")
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioBorderStrong),
                    modifier = Modifier.testTag("export_csv_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(15.dp), tint = StudioInk)
                    Spacer(Modifier.width(4.dp))
                    Text("Export CSV", fontSize = 12.sp, color = StudioInk)
                }

                OutlinedButton(
                    onClick = {
                        val csv = StudioUtils.buildAnalyticsCsv(workspace, timeframeDays, platformFilter)
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "${workspace.name} Analytics (${timeframeDays}D)")
                            putExtra(Intent.EXTRA_TEXT, csv)
                        }
                        context.startActivity(Intent.createChooser(share, "Share Analytics CSV"))
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioBorderStrong),
                    modifier = Modifier.testTag("share_csv_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(14.dp), tint = StudioInk)
                    Spacer(Modifier.width(4.dp))
                    Text("Share CSV", fontSize = 12.sp, color = StudioInk)
                }
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("Total Followers", StudioUtils.formatNum(totalFollowers), Icons.Filled.Group, Modifier.weight(1f))
                    KpiCard("Post Reach", StudioUtils.formatNum(totalReach), Icons.Filled.Visibility, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("Likes & Reactions", StudioUtils.formatNum(totalLikes), Icons.Filled.Favorite, Modifier.weight(1f))
                    KpiCard("Total Comments", StudioUtils.formatNum(totalComments), Icons.Filled.ModeComment, Modifier.weight(1f))
                }
                KpiCard("Avg Engagement Rate", String.format(Locale.US, "%.2f%%", avgEng), Icons.Filled.TrendingUp)
            }
        }

        // Interactive Daily Reach Trend Area Chart
        item {
            val inspectedPoint = selectedChartIndex?.let { idx -> trendData.getOrNull(idx) }
            StudioCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${trendData.size}-Day Daily Reach Trend", style = MaterialTheme.typography.titleSmall)
                            Text("Tap or drag chart to inspect exact daily metrics", style = MaterialTheme.typography.bodySmall)
                        }
                        if (inspectedPoint != null) {
                            Text(
                                text = "Clear",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = StudioInkSubtle,
                                modifier = Modifier.clickable { selectedChartIndex = null }.padding(6.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showIg) LegendDot(IgPink, "Instagram")
                        if (showFb) LegendDot(FbBlue, "Facebook")
                        if (showX) LegendDot(StudioInk, "X")
                        if (showYt) LegendDot(YtRed, "YouTube")
                    }

                    // Exact Day Readout Tooltip Card
                    if (inspectedPoint != null) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StudioSurfaceAlt,
                            border = BorderStroke(1.dp, StudioBorderStrong),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(inspectedPoint.date, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StudioInk)
                                    val totalVisible = (if (showIg) inspectedPoint.instagramReach else 0L) +
                                        (if (showFb) inspectedPoint.facebookReach else 0L) +
                                        (if (showX) inspectedPoint.xReach else 0L) +
                                        (if (showYt) inspectedPoint.youtubeReach else 0L)
                                    Text(
                                        "Total: ${StudioUtils.formatNum(totalVisible)}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EmeraldText
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    if (showIg) MiniStat("IG", StudioUtils.formatNum(inspectedPoint.instagramReach))
                                    if (showFb) MiniStat("FB", StudioUtils.formatNum(inspectedPoint.facebookReach))
                                    if (showX) MiniStat("X", StudioUtils.formatNum(inspectedPoint.xReach))
                                    if (showYt) MiniStat("YT", StudioUtils.formatNum(inspectedPoint.youtubeReach))
                                    MiniStat("Views", StudioUtils.formatNum(inspectedPoint.views))
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    ReachAreaChart(
                        data = trendData,
                        showIg = showIg,
                        showFb = showFb,
                        showX = showX,
                        showYt = showYt,
                        selectedIndex = selectedChartIndex,
                        onSelectIndex = { selectedChartIndex = it },
                        modifier = Modifier.fillMaxWidth().height(200.dp)
                    )
                }
            }
        }

        // Platform Breakdown Bar Chart (IG, FB, X, YT)
        item {
            StudioCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Platform Breakdown", style = MaterialTheme.typography.titleSmall)
                    Text("Synced Likes & Comments across IG, FB, X & YT", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        LegendDot(StudioInk, "Likes")
                        LegendDot(EmeraldSolid, "Comments")
                    }
                    Spacer(Modifier.height(12.dp))
                    BreakdownBarChart(
                        items = breakdownStats,
                        modifier = Modifier.fillMaxWidth().height(165.dp)
                    )
                }
            }
        }

        // Connected Account Snapshots
        item {
            Text("Connected Account Snapshots", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                filteredAccounts.forEach { acc ->
                    StudioCard {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(acc.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${StudioUtils.formatNum(acc.followersCount)} followers • ${timeframeDays}d reach: ${StudioUtils.formatNum((acc.followersCount * (timeframeDays / 21.0)).roundToLong())}",
                                    fontSize = 11.sp,
                                    color = StudioInkSubtle
                                )
                            }
                            PlatformBadge(acc.platformType, compact = true)
                        }
                    }
                }
            }
        }

        // Sortable Post Performance Leaderboard
        item {
            StudioCard {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Post Performance Leaderboard", style = MaterialTheme.typography.titleSmall)
                        Text("${rows.size} tracked", fontSize = 11.sp, color = StudioInkFaint)
                    }
                    HorizontalDivider(color = StudioBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("reach" to "Reach", "views" to "Views", "likes" to "Likes", "comments" to "Comments", "shares" to "Shares", "eng" to "Eng %").forEach { (key, lbl) ->
                            val active = sortField == key
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) StudioInk else StudioSurfaceAlt,
                                modifier = Modifier.clickable {
                                    if (sortField == key) sortDesc = !sortDesc else {
                                        sortField = key
                                        sortDesc = true
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(lbl, fontSize = 11.sp, color = if (active) Color.White else StudioInkMuted)
                                    Icon(
                                        Icons.Filled.SwapVert,
                                        contentDescription = null,
                                        tint = if (active) Color.White else StudioInkFaint,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (rows.isEmpty()) {
                        Text(
                            text = "No synced posts found for this platform filter.",
                            fontSize = 12.sp,
                            color = StudioInkSubtle,
                            modifier = Modifier.padding(20.dp)
                        )
                    } else {
                        rows.forEach { r ->
                            HorizontalDivider(color = StudioBorder)
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = r.caption,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Surface(shape = RoundedCornerShape(999.dp), color = EmeraldBg) {
                                        Text(
                                            text = "${r.engagementRate}%",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = EmeraldText,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${r.platform.uppercase()} • ${r.displayName}",
                                    fontSize = 10.sp,
                                    color = StudioInkFaint
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    MiniStat("Reach", StudioUtils.formatNum(r.reach))
                                    MiniStat("Views", StudioUtils.formatNum(r.views))
                                    MiniStat("Likes", StudioUtils.formatNum(r.likes))
                                    MiniStat("Comments", StudioUtils.formatNum(r.comments))
                                    MiniStat("Shares", StudioUtils.formatNum(r.shares))
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

private data class PlatformBreakdownItem(val label: String, val likes: Long, val comments: Long)

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(5.dp))
        Text(label, fontSize = 11.sp, color = StudioInkMuted)
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column {
        Text(label, fontSize = 9.sp, color = StudioInkFaint)
        Text(value, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = StudioInk)
    }
}

@Composable
private fun ReachAreaChart(
    data: List<DailyMetric>,
    showIg: Boolean,
    showFb: Boolean,
    showX: Boolean,
    showYt: Boolean,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (data.size < 2) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text("Not enough trend data yet", fontSize = 12.sp, color = StudioInkFaint)
        }
        return
    }
    val maxVal = max(
        100f,
        data.maxOf {
            listOf(
                if (showIg) it.instagramReach else 0L,
                if (showFb) it.facebookReach else 0L,
                if (showX) it.xReach else 0L,
                if (showYt) it.youtubeReach else 0L
            ).max()
        }.toFloat() * 1.15f
    )
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(data) {
                    detectTapGestures { offset ->
                        val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val idx = (ratio * (data.size - 1)).roundToInt().coerceIn(0, data.lastIndex)
                        onSelectIndex(idx)
                    }
                }
                .pointerInput(data) {
                    detectHorizontalDragGestures { change, _ ->
                        val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val idx = (ratio * (data.size - 1)).roundToInt().coerceIn(0, data.lastIndex)
                        onSelectIndex(idx)
                    }
                }
                .testTag("reach_area_chart")
        ) {
            val w = size.width
            val h = size.height
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
            for (i in 0..3) {
                val y = h * i / 3f
                drawLine(StudioBorder, Offset(0f, y), Offset(w, y), strokeWidth = 1.5f, pathEffect = dash)
            }

            fun drawSeries(values: List<Float>, lineColor: Color, fillTop: Color) {
                val step = w / (values.size - 1).coerceAtLeast(1)
                val linePath = Path()
                val fillPath = Path()
                values.forEachIndexed { idx, v ->
                    val x = idx * step
                    val y = h - (v / maxVal) * h
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, h)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                fillPath.lineTo(w, h)
                fillPath.close()
                drawPath(fillPath, brush = Brush.verticalGradient(listOf(fillTop.copy(alpha = 0.35f), Color.Transparent)))
                drawPath(linePath, color = lineColor, style = Stroke(width = 3.2f, cap = StrokeCap.Round))
            }

            if (showYt) drawSeries(data.map { it.youtubeReach.toFloat() }, YtRed, YtRedBorder)
            if (showX) drawSeries(data.map { it.xReach.toFloat() }, StudioInk, StudioBorderStrong)
            if (showFb) drawSeries(data.map { it.facebookReach.toFloat() }, FbBlue, FbBlueBorder)
            if (showIg) drawSeries(data.map { it.instagramReach.toFloat() }, IgPink, IgPinkBorder)

            // Crosshair and dots for inspected day
            if (selectedIndex != null && selectedIndex in data.indices) {
                val step = w / (data.size - 1).coerceAtLeast(1)
                val x = selectedIndex * step
                drawLine(
                    color = StudioInk.copy(alpha = 0.45f),
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                )
                val pt = data[selectedIndex]
                fun dot(value: Long, color: Color) {
                    val y = h - (value.toFloat() / maxVal) * h
                    drawCircle(Color.White, radius = 7f, center = Offset(x, y))
                    drawCircle(color, radius = 4.5f, center = Offset(x, y))
                }
                if (showYt) dot(pt.youtubeReach, YtRed)
                if (showX) dot(pt.xReach, StudioInk)
                if (showFb) dot(pt.facebookReach, FbBlue)
                if (showIg) dot(pt.instagramReach, IgPink)
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(data.first().date.takeLast(5), fontSize = 10.sp, color = StudioInkFaint)
            Text(data[data.size / 2].date.takeLast(5), fontSize = 10.sp, color = StudioInkFaint)
            Text(data.last().date.takeLast(5), fontSize = 10.sp, color = StudioInkFaint)
        }
    }
}

@Composable
private fun BreakdownBarChart(
    items: List<PlatformBreakdownItem>,
    modifier: Modifier = Modifier
) {
    val maxVal = max(10f, items.flatMap { listOf(it.likes, it.comments) }.maxOrNull()?.toFloat()?.times(1.15f) ?: 10f)
    Column(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val w = size.width
            val h = size.height
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
            for (i in 0..2) {
                val y = h * i / 2f
                drawLine(StudioBorder, Offset(0f, y), Offset(w, y), strokeWidth = 1.5f, pathEffect = dash)
            }
            val slotW = w / items.size.coerceAtLeast(1)
            val barW = slotW * 0.24f
            val gap = 6f
            items.forEachIndexed { idx, item ->
                val centerX = slotW * idx + slotW / 2f
                val likesH = (item.likes / maxVal) * h
                val commentsH = (item.comments / maxVal) * h
                if (likesH > 0f) {
                    drawRoundRect(
                        color = StudioInk,
                        topLeft = Offset(centerX - barW - gap / 2f, h - likesH),
                        size = Size(barW, likesH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
                if (commentsH > 0f) {
                    drawRoundRect(
                        color = EmeraldSolid,
                        topLeft = Offset(centerX + gap / 2f, h - commentsH),
                        size = Size(barW, commentsH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            items.forEach { item ->
                Text(item.label, fontSize = 11.sp, color = StudioInkMuted, fontWeight = FontWeight.Medium)
            }
        }
    }
}
