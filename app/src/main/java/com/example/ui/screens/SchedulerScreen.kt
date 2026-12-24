package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PostReminderScheduler
import com.example.data.StudioUtils
import com.example.model.PostRecord
import com.example.model.ScheduleConfig
import com.example.model.Workspace
import com.example.ui.components.StudioCard
import com.example.ui.theme.AmberBg
import com.example.ui.theme.AmberText
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.EmeraldText
import com.example.ui.theme.IndigoBg
import com.example.ui.theme.IndigoText
import com.example.ui.theme.RedBg
import com.example.ui.theme.RedSolid
import com.example.ui.theme.RedText
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderStrong
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkFaint
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioInkSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceAlt
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val WEEKDAYS = listOf(
    1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchedulerScreen(
    workspace: Workspace,
    isReadOnly: Boolean,
    onSaveConfig: (ScheduleConfig) -> Unit,
    onPostAction: (String, String, String?) -> Unit,
    onEditPost: (PostRecord) -> Unit,
    onDuplicatePost: (PostRecord) -> Unit,
    onTestReminder: () -> Unit = {}
) {
    val context = LocalContext.current
    var config by remember(workspace.id, workspace.scheduleConfig) { mutableStateOf(workspace.scheduleConfig) }
    var weekOffset by remember { mutableIntStateOf(0) }
    var selectedDateKey by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember(workspace.id) { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("scheduled") }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onTestReminder()
    }

    val tz = remember(config.timezone) { TimeZone.getTimeZone(config.timezone.ifBlank { "Asia/Kolkata" }) }
    val dayKeyFmt = remember(tz) { SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz } }
    val dayShortFmt = remember(tz) { SimpleDateFormat("EEE", Locale.US).apply { timeZone = tz } }
    val dayNumFmt = remember(tz) { SimpleDateFormat("d", Locale.US).apply { timeZone = tz } }
    val monthFmt = remember(tz) { SimpleDateFormat("MMMM yyyy", Locale.US).apply { timeZone = tz } }

    val weekDays = remember(weekOffset, tz) {
        val cal = Calendar.getInstance(tz)
        cal.set(Calendar.HOUR_OF_DAY, 12)
        cal.set(Calendar.MINUTE, 0)
        cal.add(Calendar.WEEK_OF_YEAR, weekOffset)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val daysSinceMon = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
        cal.add(Calendar.DAY_OF_YEAR, -daysSinceMon)
        (0..6).map { offset ->
            val d = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            Triple(dayKeyFmt.format(d.time), dayShortFmt.format(d.time), dayNumFmt.format(d.time))
        }
    }
    val todayKey = remember(tz) { dayKeyFmt.format(Date()) }
    val weekMonthLabel = remember(weekOffset, tz) {
        val ms = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
            .parse(weekDays.first().first)?.time ?: System.currentTimeMillis()
        monthFmt.format(Date(ms))
    }

    val nextSlot = remember(config, workspace.posts) {
        StudioUtils.computeNextAvailableSlot(config, workspace.posts)
    }
    val accountMap = remember(workspace.accounts) { workspace.accounts.associateBy { it.id } }

    val allScheduled = remember(workspace.posts) {
        workspace.posts
            .filter { it.status == "scheduled" }
            .sortedBy { StudioUtils.parseIsoMillis(it.scheduledForIso) ?: Long.MAX_VALUE }
    }

    val scheduledByDay = remember(allScheduled, dayKeyFmt) {
        allScheduled.groupBy { post ->
            val ms = StudioUtils.parseIsoMillis(post.scheduledForIso)
            if (ms != null) dayKeyFmt.format(Date(ms)) else "unscheduled"
        }
    }

    val visiblePosts = remember(workspace.posts, statusFilter, searchQuery, selectedDateKey, scheduledByDay) {
        val q = searchQuery.trim().lowercase(Locale.US)
        val base = when (statusFilter) {
            "all" -> workspace.posts
            "scheduled" -> if (selectedDateKey == null) allScheduled else scheduledByDay[selectedDateKey].orEmpty()
            "failed" -> workspace.posts.filter { it.status == "failed" || it.status == "partial_failed" }
            else -> workspace.posts.filter { it.status == statusFilter }
        }
        val filtered = if (q.isEmpty()) base else base.filter { p ->
            p.caption.lowercase(Locale.US).contains(q) ||
                p.status.lowercase(Locale.US).contains(q) ||
                p.hashtags.any { it.lowercase(Locale.US).contains(q) }
        }
        if (statusFilter == "scheduled") {
            filtered.sortedBy { StudioUtils.parseIsoMillis(it.scheduledForIso) ?: Long.MAX_VALUE }
        } else filtered
    }

    val statusCounts = remember(workspace.posts) {
        mapOf(
            "all" to workspace.posts.size,
            "scheduled" to workspace.posts.count { it.status == "scheduled" },
            "draft" to workspace.posts.count { it.status == "draft" },
            "published" to workspace.posts.count { it.status == "published" },
            "failed" to workspace.posts.count { it.status == "failed" || it.status == "partial_failed" }
        )
    }

    val draftPosts = remember(workspace.posts) {
        workspace.posts.filter { it.status == "draft" }
    }

    val openAddTimePicker = {
        TimePickerDialog(context, { _, hour, min ->
            val formatted = String.format(Locale.US, "%02d:%02d", hour, min)
            if (formatted !in config.times) {
                config = config.copy(times = (config.times + formatted).sorted())
            }
        }, 18, 0, true).show()
    }

    val openReschedulePicker: (String) -> Unit = { postId ->
        val cal = Calendar.getInstance()
        DatePickerDialog(context, { _, y, m, d ->
            TimePickerDialog(context, { _, hour, min ->
                val picked = Calendar.getInstance().apply {
                    set(y, m, d, hour, min, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val utcFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                onPostAction(postId, "reschedule", utcFmt.format(picked.time))
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Smart Scheduler", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Weekly strip calendar & clash-free recurring auto-queue slots.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !PostReminderScheduler.hasNotificationPermission(context)) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onTestReminder()
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioBorderStrong),
                    modifier = Modifier.testTag("test_reminder_button")
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = "Test reminder", modifier = Modifier.size(14.dp), tint = StudioInk)
                    Spacer(Modifier.width(4.dp))
                    Text("Test Alert", fontSize = 11.sp, color = StudioInk)
                }
            }
            if (nextSlot != null) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldBg,
                    border = BorderStroke(1.dp, EmeraldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Next Open Slot: ${nextSlot.localDisplay}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Weekly Strip Calendar
        item {
            StudioCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(weekMonthLabel, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (selectedDateKey == null) "Showing all scheduled days" else "Filtered: $selectedDateKey",
                                fontSize = 11.sp,
                                color = StudioInkSubtle
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (selectedDateKey != null) {
                                TextButton(onClick = { selectedDateKey = null }) {
                                    Text("All Days", fontSize = 11.sp, color = StudioInk)
                                }
                            }
                            IconButton(onClick = { weekOffset -= 1 }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous week")
                            }
                            IconButton(onClick = { weekOffset += 1 }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next week")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weekDays.forEach { (key, dayName, dayNum) ->
                            val isSelected = selectedDateKey == key
                            val isToday = key == todayKey
                            val count = scheduledByDay[key]?.size ?: 0
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    isSelected -> StudioInk
                                    isToday -> StudioSurfaceAlt
                                    else -> StudioSurface
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isSelected -> StudioInk
                                        isToday -> StudioInk.copy(alpha = 0.35f)
                                        else -> StudioBorder
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedDateKey = if (isSelected) null else key }
                                    .testTag("week_day_$key")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = dayName.uppercase(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) Color.White.copy(alpha = 0.7f) else StudioInkFaint
                                    )
                                    Text(
                                        text = dayNum,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else StudioInk
                                    )
                                    // Indicator dots for scheduled posts
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.height(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        repeat(count.coerceAtMost(3)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) EmeraldSolid else EmeraldSolid)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Queue & All Posts Search + Status Filters
        item {
            StudioCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when (statusFilter) {
                                    "all" -> "All Workspace Posts (${visiblePosts.size})"
                                    "scheduled" -> "Scheduled Queue (${visiblePosts.size})"
                                    "draft" -> "Drafts (${visiblePosts.size})"
                                    "published" -> "Published (${visiblePosts.size})"
                                    else -> "Failed Posts (${visiblePosts.size})"
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        if (visiblePosts.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    val header = "${workspace.name} • ${statusFilter.replaceFirstChar { it.uppercase() }} (${visiblePosts.size})"
                                    val lines = visiblePosts.take(10).mapIndexed { idx, p ->
                                        val whenLabel = if (p.scheduledForIso != null) {
                                            StudioUtils.formatDisplayDateTime(p.scheduledForIso, config.timezone)
                                        } else {
                                            p.status.uppercase()
                                        }
                                        val targets = p.targetAccountIds.joinToString(", ") { id ->
                                            accountMap[id]?.let { "${it.platformType.shortCode} ${it.displayName}" } ?: id
                                        }
                                        val snippet = p.caption.trim().replace("\n", " ").take(90)
                                        "${idx + 1}. [$whenLabel] ${p.status.uppercase()}\n   $snippet${if (targets.isNotBlank()) "\n   -> $targets" else ""}"
                                    }
                                    val extra = if (visiblePosts.size > 10) "\n\n...and ${visiblePosts.size - 10} more post(s)." else ""
                                    StudioUtils.shareViaWhatsApp(
                                        context = context,
                                        text = "$header\n\n${lines.joinToString("\n\n")}$extra",
                                        chooserTitle = "Share schedule via WhatsApp"
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, EmeraldBorder),
                                modifier = Modifier.testTag("share_schedule_whatsapp_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "Share schedule to WhatsApp", modifier = Modifier.size(13.dp), tint = EmeraldText)
                                Spacer(Modifier.width(4.dp))
                                Text("WhatsApp", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = EmeraldText)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search captions, hashtags...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("queue_search_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "all" to "All",
                            "scheduled" to "Scheduled",
                            "draft" to "Drafts",
                            "published" to "Published",
                            "failed" to "Failed"
                        ).forEach { (id, label) ->
                            val active = statusFilter == id
                            val count = statusCounts[id] ?: 0
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (active) StudioInk else StudioSurfaceAlt,
                                border = BorderStroke(1.dp, if (active) StudioInk else StudioBorder),
                                modifier = Modifier
                                    .clickable {
                                        statusFilter = id
                                        if (id != "scheduled") selectedDateKey = null
                                    }
                                    .testTag("queue_filter_$id")
                            ) {
                                Text(
                                    text = "$label ($count)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (active) Color.White else StudioInkMuted,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    if (visiblePosts.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StudioSurfaceAlt,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when {
                                    searchQuery.isNotBlank() -> "No posts match \"$searchQuery\"."
                                    selectedDateKey != null -> "No posts scheduled on $selectedDateKey."
                                    else -> "No posts in this view yet."
                                },
                                fontSize = 12.sp,
                                color = StudioInkSubtle,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    } else {
                        visiblePosts.forEach { item ->
                            HorizontalDivider(color = StudioBorder)
                            Column(modifier = Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (item.scheduledForIso != null) {
                                            StudioUtils.formatDisplayDateTime(item.scheduledForIso, config.timezone)
                                        } else {
                                            item.createdAt.take(10)
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = StudioInk
                                    )
                                    val (badgeBg, badgeFg) = when (item.status) {
                                        "published" -> EmeraldBg to EmeraldText
                                        "scheduled" -> IndigoBg to IndigoText
                                        "failed", "partial_failed" -> RedBg to RedText
                                        else -> AmberBg to AmberText
                                    }
                                    Surface(shape = RoundedCornerShape(999.dp), color = badgeBg) {
                                        Text(
                                            text = item.status.replace('_', ' ').uppercase(),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeFg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = item.caption.ifBlank { "(No caption)" },
                                    fontSize = 12.sp,
                                    color = StudioInkMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    item.targetAccountIds.forEach { id ->
                                        val acc = accountMap[id]
                                        Surface(shape = RoundedCornerShape(6.dp), color = StudioSurfaceAlt) {
                                            Text(
                                                text = if (acc != null) "${acc.platformType.shortCode}: ${acc.displayName}" else id,
                                                fontSize = 10.sp,
                                                color = StudioInkMuted,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (item.status == "scheduled" || item.status == "draft") {
                                        Button(
                                            onClick = { onPostAction(item.id, "publish_now", null) },
                                            enabled = !isReadOnly,
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = StudioInk)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(12.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Publish", fontSize = 11.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { onEditPost(item) },
                                            enabled = !isReadOnly,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(12.dp), tint = IndigoText)
                                            Spacer(Modifier.width(3.dp))
                                            Text("Edit", fontSize = 11.sp, color = IndigoText)
                                        }
                                    }
                                    if (item.status == "scheduled") {
                                        OutlinedButton(
                                            onClick = { openReschedulePicker(item.id) },
                                            enabled = !isReadOnly,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Filled.EditCalendar, contentDescription = null, modifier = Modifier.size(13.dp), tint = StudioInk)
                                            Spacer(Modifier.width(3.dp))
                                            Text("Move", fontSize = 11.sp, color = StudioInk)
                                        }
                                    }
                                    TextButton(onClick = { onDuplicatePost(item) }, enabled = !isReadOnly) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(12.dp), tint = StudioInkMuted)
                                        Spacer(Modifier.width(3.dp))
                                        Text("Copy", fontSize = 11.sp, color = StudioInkMuted)
                                    }
                                    TextButton(
                                        onClick = {
                                            val whenLabel = if (item.scheduledForIso != null) {
                                                "Scheduled: ${StudioUtils.formatDisplayDateTime(item.scheduledForIso, config.timezone)}"
                                            } else {
                                                "Status: ${item.status.replace('_', ' ').uppercase()}"
                                            }
                                            val targets = item.targetAccountIds.joinToString(", ") { id ->
                                                accountMap[id]?.let { "${it.platformType.shortCode}: ${it.displayName}" } ?: id
                                            }
                                            val tags = item.hashtags.joinToString(" ")
                                            val shareBody = buildString {
                                                appendLine(workspace.name)
                                                appendLine(whenLabel)
                                                if (targets.isNotBlank()) appendLine("Accounts: $targets")
                                                appendLine()
                                                append(item.caption.ifBlank { "(No caption)" })
                                                if (tags.isNotBlank()) {
                                                    appendLine()
                                                    appendLine()
                                                    append(tags)
                                                }
                                            }.trim()
                                            StudioUtils.shareViaWhatsApp(
                                                context = context,
                                                text = shareBody,
                                                chooserTitle = "Share post via WhatsApp"
                                            )
                                        },
                                        modifier = Modifier.testTag("share_post_whatsapp_${item.id}")
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = "Share via WhatsApp", modifier = Modifier.size(12.dp), tint = EmeraldText)
                                        Spacer(Modifier.width(3.dp))
                                        Text("WhatsApp", fontSize = 11.sp, color = EmeraldText)
                                    }
                                    if (item.status == "scheduled") {
                                        TextButton(onClick = { onPostAction(item.id, "move_to_draft", null) }, enabled = !isReadOnly) {
                                            Text("Draft", fontSize = 11.sp, color = StudioInkMuted)
                                        }
                                    }
                                    IconButton(onClick = { onPostAction(item.id, "delete", null) }, enabled = !isReadOnly) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = RedSolid, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recurring Slots Card
        item {
            StudioCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Recurring Slots (${config.timezone})", style = MaterialTheme.typography.titleSmall)
                        }
                        Button(
                            onClick = { onSaveConfig(config) },
                            enabled = !isReadOnly,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StudioInk),
                            modifier = Modifier.testTag("save_slots_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save", fontSize = 12.sp)
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WEEKDAYS.forEach { (dayId, label) ->
                            val active = dayId in config.daysOfWeek
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) StudioInk else StudioSurface,
                                border = BorderStroke(1.dp, if (active) StudioInk else StudioBorder),
                                modifier = Modifier.clickable(enabled = !isReadOnly) {
                                    config = config.copy(
                                        daysOfWeek = if (active) config.daysOfWeek - dayId
                                        else (config.daysOfWeek + dayId).sorted()
                                    )
                                }
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (active) Color.White else StudioInkMuted,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        config.times.forEach { t ->
                            Surface(shape = RoundedCornerShape(999.dp), color = StudioSurfaceAlt) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(t, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    if (!isReadOnly) {
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove $t",
                                            tint = StudioInkSubtle,
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clickable { config = config.copy(times = config.times - t) }
                                        )
                                    }
                                }
                            }
                        }
                        if (!isReadOnly) {
                            OutlinedButton(
                                onClick = openAddTimePicker,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, StudioBorderStrong)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(14.dp), tint = StudioInk)
                                Spacer(Modifier.width(3.dp))
                                Text("Add Time", fontSize = 11.sp, color = StudioInk)
                            }
                        }
                    }
                }
            }
        }

        // Saved Drafts (quick summary when viewing scheduled tab)
        if (statusFilter == "scheduled" && draftPosts.isNotEmpty()) {
            item {
                StudioCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Saved Drafts (${draftPosts.size})", style = MaterialTheme.typography.titleSmall)
                        draftPosts.forEach { d ->
                            HorizontalDivider(color = StudioBorder)
                            Column(modifier = Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = d.caption.ifBlank { "(No caption)" },
                                    fontSize = 12.sp,
                                    color = StudioInkMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { onEditPost(d) }, enabled = !isReadOnly) {
                                        Text("Edit", fontSize = 11.sp, color = IndigoText)
                                    }
                                    TextButton(onClick = { onDuplicatePost(d) }, enabled = !isReadOnly) {
                                        Text("Copy", fontSize = 11.sp, color = StudioInkMuted)
                                    }
                                    TextButton(onClick = { onPostAction(d.id, "publish_now", null) }, enabled = !isReadOnly) {
                                        Text("Publish", fontSize = 11.sp, color = StudioInk)
                                    }
                                    Spacer(Modifier.weight(1f))
                                    IconButton(onClick = { onPostAction(d.id, "delete", null) }, enabled = !isReadOnly) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete draft", tint = RedSolid, modifier = Modifier.size(18.dp))
                                    }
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
