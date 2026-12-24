package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.MediaPreFlight
import com.example.data.PostReminderScheduler
import com.example.data.StudioUtils
import com.example.model.CaptionTemplate
import com.example.model.ComposerDraft
import com.example.model.DraftHandoff
import com.example.model.HashtagPack
import com.example.model.MediaItem
import com.example.model.PlatformOverrides
import com.example.model.PostRecord
import com.example.model.Workspace
import com.example.ui.components.ApiPayloadDialog
import com.example.ui.components.LivePlatformPreviewCard
import com.example.ui.components.MediaAspectRatioDialog
import com.example.ui.components.PlatformCharacterCountBars
import com.example.ui.components.StudioCard
import com.example.ui.components.TemplatesAndPacksSheet
import com.example.ui.theme.AmberBg
import com.example.ui.theme.AmberBorder
import com.example.ui.theme.AmberSolid
import com.example.ui.theme.AmberText
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.IndigoBg
import com.example.ui.theme.IndigoBorder
import com.example.ui.theme.IndigoText
import com.example.ui.theme.RedSolid
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderStrong
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkFaint
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioInkSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceAlt
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PublisherScreen(
    workspace: Workspace,
    isReadOnly: Boolean,
    isPublishing: Boolean,
    isProcessingMedia: Boolean,
    lastPublishedPost: PostRecord?,
    draftHandoff: DraftHandoff?,
    onDraftConsumed: () -> Unit,
    onProcessMedia: (List<android.net.Uri>, (List<MediaItem>) -> Unit) -> Unit,
    onTransformMedia: (MediaItem, MediaPreFlight.AspectPreset, MediaPreFlight.FitMode, (MediaItem) -> Unit) -> Unit,
    onApplyWatermark: (MediaItem, String, MediaPreFlight.WatermarkPosition, (MediaItem) -> Unit) -> Unit = { _, _, _, _ -> },
    onAutoSaveDraft: (ComposerDraft) -> Unit = {},
    onClearAutoDraft: () -> Unit = {},
    onPublishNow: (String, List<String>, List<MediaItem>, List<String>, PlatformOverrides) -> Unit,
    onSaveDraft: (String, List<String>, List<MediaItem>, List<String>, PlatformOverrides) -> Unit,
    onUpdatePost: (String, String, List<String>, List<MediaItem>, List<String>, PlatformOverrides, String?) -> Unit,
    onSchedule: (String, List<String>, List<MediaItem>, List<String>, PlatformOverrides, Boolean, String?) -> Unit,
    onRetryFailed: (PostRecord) -> Unit,
    onEditPost: (PostRecord) -> Unit,
    onDuplicatePost: (PostRecord) -> Unit,
    onSaveTemplate: (String, String, String) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onSavePack: (String, String) -> Unit,
    onDeletePack: (String) -> Unit,
    onShowMessage: (Boolean, String) -> Unit
) {
    val context = LocalContext.current
    val accounts = workspace.accounts
    val savedDraft = workspace.composerDraft

    var selectedIds by remember(workspace.id) {
        mutableStateOf(
            savedDraft?.targetAccountIds?.takeIf { it.isNotEmpty() }?.toSet()
                ?: accounts.map { it.id }.toSet()
        )
    }
    var caption by remember(workspace.id) { mutableStateOf(savedDraft?.caption.orEmpty()) }
    var hashtagsText by remember(workspace.id) { mutableStateOf(savedDraft?.hashtagsText.orEmpty()) }
    var media by remember(workspace.id) { mutableStateOf(savedDraft?.media.orEmpty()) }
    var showOverrides by remember { mutableStateOf(false) }
    var ytTitle by remember(workspace.id) { mutableStateOf(savedDraft?.overrides?.youtubeTitle.orEmpty()) }
    var ytPrivacy by remember(workspace.id) { mutableStateOf(savedDraft?.overrides?.youtubePrivacy ?: "public") }
    var xCaption by remember(workspace.id) { mutableStateOf(savedDraft?.overrides?.xCaption.orEmpty()) }
    var fbLink by remember(workspace.id) { mutableStateOf(savedDraft?.overrides?.fbLink.orEmpty()) }
    var igAltText by remember(workspace.id) { mutableStateOf(savedDraft?.overrides?.igAltText.orEmpty()) }
    var igFirstComment by remember(workspace.id) { mutableStateOf(savedDraft?.overrides?.igFirstComment.orEmpty()) }
    var customScheduleIso by remember { mutableStateOf<String?>(null) }
    var showPayloadDialog by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }
    var cropTargetMedia by remember { mutableStateOf<MediaItem?>(null) }
    var recentSearchQuery by remember(workspace.id) { mutableStateOf("") }
    var editingPostId by remember(workspace.id) { mutableStateOf<String?>(null) }
    var editingStatusLabel by remember(workspace.id) { mutableStateOf<String?>(null) }
    var draftSavedIndicator by remember(workspace.id) { mutableStateOf(savedDraft != null) }

    // Prune disconnected IDs cleanly
    LaunchedEffect(accounts) {
        val valid = accounts.map { it.id }.toSet()
        selectedIds = selectedIds.filter { it in valid }.toSet()
    }

    // Consume handoff from AI Repurpose, Edit, Duplicate, Share Sheet, or Drafts
    LaunchedEffect(draftHandoff) {
        if (draftHandoff != null) {
            caption = draftHandoff.caption
            hashtagsText = draftHandoff.hashtags.joinToString(" ")
            if (draftHandoff.media.isNotEmpty()) media = draftHandoff.media
            xCaption = draftHandoff.overrides.xCaption
            ytTitle = draftHandoff.overrides.youtubeTitle
            igAltText = draftHandoff.overrides.igAltText
            igFirstComment = draftHandoff.overrides.igFirstComment
            fbLink = draftHandoff.overrides.fbLink
            if (draftHandoff.targetAccountIds.isNotEmpty()) {
                val valid = accounts.map { it.id }.toSet()
                selectedIds = draftHandoff.targetAccountIds.filter { it in valid }.toSet()
            }
            editingPostId = draftHandoff.editingPostId
            editingStatusLabel = draftHandoff.editingStatusLabel
            customScheduleIso = draftHandoff.editingScheduledForIso
            onDraftConsumed()
        }
    }

    // Debounced auto-save to Room whenever typing/modifying a non-edit draft
    LaunchedEffect(caption, hashtagsText, media, selectedIds, ytTitle, ytPrivacy, xCaption, fbLink, igAltText, igFirstComment, editingPostId) {
        if (editingPostId != null || isReadOnly) return@LaunchedEffect
        kotlinx.coroutines.delay(550)
        val hasContent = caption.isNotBlank() || hashtagsText.isNotBlank() || media.isNotEmpty() ||
            xCaption.isNotBlank() || ytTitle.isNotBlank() || fbLink.isNotBlank() || igAltText.isNotBlank() || igFirstComment.isNotBlank()
        onAutoSaveDraft(
            ComposerDraft(
                caption = caption,
                hashtagsText = hashtagsText,
                media = media,
                targetAccountIds = selectedIds.toList(),
                overrides = PlatformOverrides(ytTitle, ytPrivacy, xCaption, fbLink, igAltText, igFirstComment),
                updatedAtMs = System.currentTimeMillis()
            )
        )
        draftSavedIndicator = hasContent
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onProcessMedia(uris) { processed -> media = media + processed }
        }
    }

    var pendingScheduleAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        pendingScheduleAction?.invoke()
        pendingScheduleAction = null
    }
    val runWithNotificationPermission: (() -> Unit) -> Unit = { action ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !PostReminderScheduler.hasNotificationPermission(context)) {
            pendingScheduleAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val parsedHashtags = remember(hashtagsText) {
        hashtagsText.split(Regex("[\\s,]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { if (it.startsWith("#")) it else "#$it" }
    }
    val fullCaption = remember(caption, parsedHashtags) {
        listOf(caption.trim(), parsedHashtags.joinToString(" "))
            .filter { it.isNotBlank() }
            .joinToString("\n\n")
    }
    val overrides = PlatformOverrides(ytTitle, ytPrivacy, xCaption, fbLink, igAltText, igFirstComment)
    val xLength = xCaption.ifBlank { fullCaption }.length

    val openDateTimePicker = {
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
                customScheduleIso = utcFmt.format(picked.time)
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
        // Header
        item {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("1-Click Publisher", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Auto-JPEG pre-flight, live previews & parallel Graph API v27.0 fan-out.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { showTemplatesSheet = true },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, StudioBorderStrong),
                        modifier = Modifier.testTag("open_templates_button")
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(15.dp), tint = StudioInk)
                        Spacer(Modifier.width(4.dp))
                        Text("Templates", fontSize = 11.sp, color = StudioInk)
                    }
                    OutlinedButton(
                        onClick = { showPayloadDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, StudioBorderStrong),
                        modifier = Modifier.testTag("view_payload_button")
                    ) {
                        Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(15.dp), tint = StudioInk)
                    }
                }
            }

            if (draftSavedIndicator && editingPostId == null) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Draft auto-saved locally",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = EmeraldSolid
                    )
                    TextButton(onClick = {
                        caption = ""
                        hashtagsText = ""
                        media = emptyList()
                        ytTitle = ""
                        xCaption = ""
                        fbLink = ""
                        igAltText = ""
                        igFirstComment = ""
                        draftSavedIndicator = false
                        onClearAutoDraft()
                    }) {
                        Text("Clear Draft", fontSize = 11.sp, color = StudioInkSubtle)
                    }
                }
            }

            if (editingPostId != null) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = IndigoBg,
                    border = BorderStroke(1.dp, IndigoBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Edit, contentDescription = null, tint = IndigoText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = editingStatusLabel ?: "Editing Existing Post",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = IndigoText
                            )
                        }
                        TextButton(onClick = {
                            editingPostId = null
                            editingStatusLabel = null
                            customScheduleIso = null
                        }) {
                            Text("Cancel", fontSize = 11.sp, color = IndigoText)
                        }
                    }
                }
            }
        }

        // Target Accounts Selector
        item {
            StudioCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "TARGET ACCOUNTS (${selectedIds.size} / ${accounts.size})",
                        style = MaterialTheme.typography.labelSmall
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuickFilterPill("All") { selectedIds = accounts.map { it.id }.toSet() }
                        QuickFilterPill("IG + FB") {
                            selectedIds = accounts.filter { it.platform == "instagram" || it.platform == "facebook" }
                                .map { it.id }.toSet()
                        }
                        workspace.presets.forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = IndigoBg,
                                border = BorderStroke(1.dp, IndigoBorder),
                                modifier = Modifier.clickable {
                                    selectedIds = preset.accountIds.filter { id -> accounts.any { it.id == id } }.toSet()
                                    if (preset.defaultHashtags.isNotEmpty()) {
                                        val existing = hashtagsText.split(Regex("[\\s,]+")).filter { it.isNotBlank() }
                                        hashtagsText = (existing + preset.defaultHashtags).distinct().joinToString(" ")
                                    }
                                    onShowMessage(true, "Applied preset \"${preset.name}\".")
                                }
                            ) {
                                Text(
                                    text = "★ ${preset.name}",
                                    color = IndigoText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        QuickFilterPill("Clear") { selectedIds = emptySet() }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        accounts.forEach { acc ->
                            val active = acc.id in selectedIds
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (active) StudioInk else StudioSurface,
                                border = BorderStroke(1.dp, if (active) StudioInk else StudioBorderStrong),
                                modifier = Modifier.clickable {
                                    selectedIds = if (active) selectedIds - acc.id else selectedIds + acc.id
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = acc.platformType.shortCode,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White.copy(alpha = 0.75f) else StudioInkSubtle
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = acc.displayName,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (active) Color.White else StudioInkMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Composer Card
        item {
            StudioCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        label = { Text("Master Caption") },
                        placeholder = { Text("Write your cross-post caption here...") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().testTag("caption_input")
                    )

                    OutlinedTextField(
                        value = hashtagsText,
                        onValueChange = { hashtagsText = it },
                        label = { Text("Hashtags") },
                        placeholder = { Text("#creatorworkflow #reelsindia #socialmedia") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    PlatformCharacterCountBars(
                        fullCaption = fullCaption,
                        xCustomText = xCaption,
                        ytTitle = ytTitle
                    )

                    // Media Pre-Flight Picker
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Media Pre-Flight", style = MaterialTheme.typography.titleSmall)
                            Text("PNG/WebP → Auto-JPEG • MP4/MOV", fontSize = 11.sp, color = StudioInkSubtle)
                        }
                        OutlinedButton(
                            onClick = {
                                mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            },
                            enabled = !isProcessingMedia,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, StudioBorderStrong),
                            modifier = Modifier.testTag("upload_media_button")
                        ) {
                            if (isProcessingMedia) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(15.dp), tint = StudioInk)
                            }
                            Spacer(Modifier.width(5.dp))
                            Text(if (isProcessingMedia) "Converting" else "Pick Media", fontSize = 12.sp, color = StudioInk)
                        }
                    }

                    if (media.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(media.size, key = { idx -> media[idx].id }) { idx ->
                                val item = media[idx]
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(92.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(StudioSurfaceAlt)
                                            .aspectRatio(1f)
                                            .clickable(enabled = item.type == "image" && !isProcessingMedia) {
                                                cropTargetMedia = item
                                            }
                                            .testTag("media_thumb_${item.id}")
                                    ) {
                                        if (item.type == "image") {
                                            AsyncImage(
                                                model = item.localUri,
                                                contentDescription = item.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Box(modifier = Modifier.fillMaxSize().background(StudioInk), contentAlignment = Alignment.Center) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.7f))
                                                .clickable { media = media.filterNot { it.id == item.id } },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(12.dp))
                                        }
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.75f),
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = Modifier.align(Alignment.BottomStart).padding(4.dp)
                                        ) {
                                            Text(
                                                text = if (media.size > 1) "#${idx + 1}" else if (item.type == "video") "VIDEO" else if (item.convertedToJpeg) "AUTO-JPEG" else "JPEG",
                                                color = Color.White,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (item.type == "image") {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(4.dp)
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(StudioInk.copy(alpha = 0.8f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Filled.Crop, contentDescription = "Crop, fit or watermark", tint = Color.White, modifier = Modifier.size(12.dp))
                                            }
                                        }
                                        if (!item.instagramAspectSafe) {
                                            Surface(
                                                color = AmberSolid,
                                                shape = RoundedCornerShape(4.dp),
                                                modifier = Modifier.align(Alignment.TopStart).padding(4.dp)
                                            ) {
                                                Text(
                                                    "IG Ratio",
                                                    color = Color.White,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (media.size > 1) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = StudioSurfaceAlt,
                                                border = BorderStroke(1.dp, StudioBorder),
                                                modifier = Modifier.clickable(enabled = idx > 0) {
                                                    val m = media.toMutableList()
                                                    val moved = m.removeAt(idx)
                                                    m.add(idx - 1, moved)
                                                    media = m
                                                }
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                                    contentDescription = "Move slide left",
                                                    tint = if (idx > 0) StudioInk else StudioInkFaint,
                                                    modifier = Modifier.size(18.dp).padding(1.dp)
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = StudioSurfaceAlt,
                                                border = BorderStroke(1.dp, StudioBorder),
                                                modifier = Modifier.clickable(enabled = idx < media.lastIndex) {
                                                    val m = media.toMutableList()
                                                    val moved = m.removeAt(idx)
                                                    m.add(idx + 1, moved)
                                                    media = m
                                                }
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = "Move slide right",
                                                    tint = if (idx < media.lastIndex) StudioInk else StudioInkFaint,
                                                    modifier = Modifier.size(18.dp).padding(1.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (media.any { it.type == "image" }) {
                            Text(
                                text = "Tap any image for 1:1 / 4:5 / 16:9 crop or brand watermark. Use arrows to reorder carousel.",
                                fontSize = 10.sp,
                                color = StudioInkSubtle
                            )
                        }
                    }

                    HorizontalDivider(color = StudioBorder)

                    // Collapsible Platform Overrides
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showOverrides = !showOverrides }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, tint = StudioInkMuted, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${if (showOverrides) "Hide" else "Show"} Platform Overrides (YT, X, FB Link, IG Alt)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = StudioInkMuted
                        )
                    }

                    AnimatedVisibility(visible = showOverrides) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StudioSurfaceAlt,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = ytTitle,
                                    onValueChange = { ytTitle = it },
                                    label = { Text("YouTube Title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                var privacyExpanded by remember { mutableStateOf(false) }
                                ExposedDropdownMenuBox(expanded = privacyExpanded, onExpandedChange = { privacyExpanded = !privacyExpanded }) {
                                    OutlinedTextField(
                                        value = ytPrivacy,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("YouTube Privacy") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(privacyExpanded) },
                                        modifier = Modifier.fillMaxWidth().menuAnchor()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = privacyExpanded,
                                        onDismissRequest = { privacyExpanded = false },
                                        modifier = Modifier.background(StudioSurface)
                                    ) {
                                        listOf("public", "unlisted", "private").forEach { mode ->
                                            DropdownMenuItem(
                                                text = { Text(mode.replaceFirstChar { it.uppercase() }) },
                                                onClick = { ytPrivacy = mode; privacyExpanded = false }
                                            )
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = xCaption,
                                    onValueChange = { xCaption = it },
                                    label = {
                                        Text(
                                            text = "X Custom Text ($xLength/280)",
                                            color = if (xLength > 280) RedSolid else StudioInkMuted
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = fbLink,
                                        onValueChange = { fbLink = it },
                                        label = { Text("FB Link") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = igAltText,
                                        onValueChange = { igAltText = it },
                                        label = { Text("IG Alt Text") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedTextField(
                                    value = igFirstComment,
                                    onValueChange = { igFirstComment = it },
                                    label = { Text("Instagram First Comment (Hashtags)") },
                                    placeholder = { Text("#reelsindia #creator #workflow") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("ig_first_comment_input")
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = StudioBorder)

                    // Quick Schedule Chips
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val utcFmt = remember {
                            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                        }
                        listOf(
                            "Today 8 PM" to {
                                val c = Calendar.getInstance()
                                c.set(Calendar.HOUR_OF_DAY, 20); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0)
                                if (c.timeInMillis < System.currentTimeMillis() + 60_000L) c.add(Calendar.DAY_OF_YEAR, 1)
                                utcFmt.format(c.time)
                            },
                            "Tomorrow 9 AM" to {
                                val c = Calendar.getInstance()
                                c.add(Calendar.DAY_OF_YEAR, 1)
                                c.set(Calendar.HOUR_OF_DAY, 9); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0)
                                utcFmt.format(c.time)
                            },
                            "Tomorrow 6 PM" to {
                                val c = Calendar.getInstance()
                                c.add(Calendar.DAY_OF_YEAR, 1)
                                c.set(Calendar.HOUR_OF_DAY, 18); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0)
                                utcFmt.format(c.time)
                            }
                        ).forEach { (label, buildIso) ->
                            QuickFilterPill(label) {
                                customScheduleIso = buildIso()
                            }
                        }
                    }

                    // Scheduling + Action Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = openDateTimePicker,
                            enabled = !isReadOnly,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, StudioBorderStrong),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp), tint = StudioInk)
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = customScheduleIso?.let { StudioUtils.formatDisplayDateTime(it) } ?: "Pick Time",
                                fontSize = 11.sp,
                                color = StudioInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val iso = customScheduleIso
                                runWithNotificationPermission {
                                    onSchedule(caption, parsedHashtags, media, selectedIds.toList(), overrides, false, iso)
                                    customScheduleIso = null
                                }
                            },
                            enabled = !isReadOnly && customScheduleIso != null,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Schedule", fontSize = 11.sp)
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val activeEditId = editingPostId
                        if (activeEditId != null) {
                            Button(
                                onClick = {
                                    onUpdatePost(activeEditId, caption, parsedHashtags, media, selectedIds.toList(), overrides, customScheduleIso)
                                    editingPostId = null
                                    editingStatusLabel = null
                                },
                                enabled = !isReadOnly && selectedIds.isNotEmpty(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoText),
                                modifier = Modifier.testTag("save_changes_button")
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Save Changes", fontSize = 12.sp)
                            }
                        }
                        Button(
                            onClick = {
                                runWithNotificationPermission {
                                    onSchedule(caption, parsedHashtags, media, selectedIds.toList(), overrides, true, null)
                                }
                            },
                            enabled = !isReadOnly && !isPublishing && selectedIds.isNotEmpty(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSolid),
                            modifier = Modifier.testTag("auto_queue_button")
                        ) {
                            Text("Auto-Queue", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { onSaveDraft(caption, parsedHashtags, media, selectedIds.toList(), overrides) },
                            enabled = !isReadOnly && !isPublishing,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("save_draft_button")
                        ) {
                            Text("Save Draft", fontSize = 12.sp, color = StudioInk)
                        }
                        Button(
                            onClick = { onPublishNow(caption, parsedHashtags, media, selectedIds.toList(), overrides) },
                            enabled = !isReadOnly && !isPublishing && selectedIds.isNotEmpty(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StudioInk),
                            modifier = Modifier.testTag("publish_now_button")
                        ) {
                            if (isPublishing) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                            }
                            Spacer(Modifier.width(5.dp))
                            Text("Publish Now (${selectedIds.size})", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Live Platform Preview Card
        item {
            LivePlatformPreviewCard(
                accounts = accounts,
                selectedIds = selectedIds,
                workspaceName = workspace.name,
                fullCaption = fullCaption,
                xCaption = xCaption,
                ytTitle = ytTitle,
                ytPrivacy = ytPrivacy,
                media = media,
                igFirstComment = igFirstComment
            )
        }

        // Per-Account Publishing Result Matrix
        if (lastPublishedPost != null) {
            item {
                StudioCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Live Publishing Matrix", style = MaterialTheme.typography.titleSmall)
                            if (lastPublishedPost.status == "partial_failed" || lastPublishedPost.status == "failed") {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = AmberBg,
                                    border = BorderStroke(1.dp, AmberBorder),
                                    modifier = Modifier.clickable(enabled = !isReadOnly) { onRetryFailed(lastPublishedPost) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = AmberText, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Retry Failed", fontSize = 11.sp, color = AmberText, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                        lastPublishedPost.results.values.forEach { r ->
                            HorizontalDivider(color = StudioBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (r.status == "published") Icons.Filled.CheckCircle else Icons.Filled.Error,
                                    contentDescription = null,
                                    tint = if (r.status == "published") EmeraldSolid else RedSolid,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${r.displayName} (${r.platform.uppercase()})", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    r.error?.let { Text(it, fontSize = 11.sp, color = RedSolid) }
                                    r.permalink?.let { Text(it, fontSize = 10.sp, color = StudioInkSubtle, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Workspace Posts
        if (workspace.posts.isNotEmpty()) {
            item {
                val filteredRecent = remember(workspace.posts, recentSearchQuery) {
                    val q = recentSearchQuery.trim().lowercase(Locale.US)
                    if (q.isEmpty()) workspace.posts.take(6)
                    else workspace.posts.filter { p ->
                        p.caption.lowercase(Locale.US).contains(q) ||
                            p.status.lowercase(Locale.US).contains(q) ||
                            p.hashtags.any { it.lowercase(Locale.US).contains(q) }
                    }.take(10)
                }
                StudioCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Recent Workspace Posts", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(
                            value = recentSearchQuery,
                            onValueChange = { recentSearchQuery = it },
                            placeholder = { Text("Search posts, hashtags, status...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("recent_posts_search")
                        )
                        if (filteredRecent.isEmpty()) {
                            Text("No posts match \"$recentSearchQuery\".", fontSize = 12.sp, color = StudioInkSubtle, modifier = Modifier.padding(vertical = 6.dp))
                        }
                        filteredRecent.forEach { post ->
                            HorizontalDivider(color = StudioBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        post.caption.ifBlank { "(No caption)" },
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${post.targetAccountIds.size} accounts • ${post.status.uppercase()}",
                                        fontSize = 10.sp,
                                        color = StudioInkSubtle
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (post.status == "draft" || post.status == "scheduled") {
                                        TextButton(onClick = { onEditPost(post) }, enabled = !isReadOnly) {
                                            Text("Edit", fontSize = 11.sp, color = IndigoText)
                                        }
                                    }
                                    TextButton(onClick = { onDuplicatePost(post) }, enabled = !isReadOnly) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(12.dp), tint = StudioInkMuted)
                                        Spacer(Modifier.width(3.dp))
                                        Text("Copy", fontSize = 11.sp, color = StudioInkMuted)
                                    }
                                    if (post.status == "partial_failed" || post.status == "failed") {
                                        TextButton(onClick = { onRetryFailed(post) }, enabled = !isReadOnly) {
                                            Text("Retry", fontSize = 11.sp, color = AmberText)
                                        }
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

    if (showPayloadDialog) {
        val json = remember(workspace.id, selectedIds, fullCaption, media, overrides) {
            JSONObject().apply {
                put("graphVersion", "v27.0")
                put("workspaceId", workspace.id)
                put("targetAccountIds", JSONArray(selectedIds.toList()))
                put("caption", fullCaption)
                put("platformPayloads", JSONObject().apply {
                    put("instagram", JSONObject().apply {
                        put("endpoint", "POST /v27.0/{ig-user-id}/media")
                        put("caption", fullCaption.take(2200))
                        put("alt_text", igAltText)
                        if (igFirstComment.isNotBlank()) put("first_comment", igFirstComment)
                    })
                    put("facebook", JSONObject().apply {
                        put("endpoint", "POST /v27.0/{page-id}/feed")
                        put("message", fullCaption)
                        if (fbLink.isNotBlank()) put("link", fbLink)
                    })
                    put("x", JSONObject().apply {
                        put("endpoint", "POST https://api.x.com/2/tweets")
                        put("text", xCaption.ifBlank { fullCaption }.take(280))
                    })
                    put("youtube", JSONObject().apply {
                        put("endpoint", "POST /upload/youtube/v3/videos")
                        put("title", ytTitle.ifBlank { caption.take(80) })
                        put("privacyStatus", ytPrivacy)
                    })
                })
            }.toString(2)
        }
        ApiPayloadDialog(payloadJson = json, onDismiss = { showPayloadDialog = false })
    }

    if (showTemplatesSheet) {
        TemplatesAndPacksSheet(
            templates = workspace.captionTemplates,
            packs = workspace.hashtagPacks,
            isReadOnly = isReadOnly,
            initialCaptionForNew = caption,
            initialTagsForNew = hashtagsText,
            onApplyTemplate = { tpl ->
                caption = tpl.body
                if (tpl.defaultHashtags.isNotEmpty()) {
                    val existing = hashtagsText.split(Regex("[\\s,]+")).filter { it.isNotBlank() }
                    hashtagsText = (existing + tpl.defaultHashtags).distinct().joinToString(" ")
                }
                onShowMessage(true, "Inserted template \"${tpl.title}\".")
            },
            onApplyPack = { pack ->
                val existing = hashtagsText.split(Regex("[\\s,]+")).filter { it.isNotBlank() }
                hashtagsText = (existing + pack.hashtags).distinct().joinToString(" ")
                onShowMessage(true, "Appended ${pack.hashtags.size} tags from \"${pack.name}\".")
            },
            onSaveTemplate = onSaveTemplate,
            onDeleteTemplate = onDeleteTemplate,
            onSavePack = onSavePack,
            onDeletePack = onDeletePack,
            onDismiss = { showTemplatesSheet = false }
        )
    }

    cropTargetMedia?.let { target ->
        val defaultWm = accounts.firstOrNull { it.platform == "instagram" }?.username
            ?: "@${workspace.name.lowercase(Locale.US).replace(" ", "")}"
        MediaAspectRatioDialog(
            item = target,
            defaultWatermarkText = defaultWm,
            isProcessing = isProcessingMedia,
            onApply = { preset, mode ->
                onTransformMedia(target, preset, mode) { updated ->
                    media = media.map { if (it.id == target.id) updated else it }
                    cropTargetMedia = null
                }
            },
            onApplyWatermark = { text, pos ->
                onApplyWatermark(target, text, pos) { updated ->
                    media = media.map { if (it.id == target.id) updated else it }
                    cropTargetMedia = null
                }
            },
            onDismiss = { cropTargetMedia = null }
        )
    }
}

@Composable
private fun QuickFilterPill(label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = StudioSurfaceAlt,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = StudioInk,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
