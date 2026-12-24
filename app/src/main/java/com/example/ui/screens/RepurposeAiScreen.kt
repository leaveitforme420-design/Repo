package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StudioUtils
import com.example.model.AiRewriteResult
import com.example.model.CachedSourcePost
import com.example.model.DraftHandoff
import com.example.model.PlatformOverrides
import com.example.model.RewriteHistoryEntry
import com.example.model.Workspace
import com.example.ui.components.StudioCard
import com.example.ui.theme.AmberBg
import com.example.ui.theme.AmberBorder
import com.example.ui.theme.AmberText
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.EmeraldText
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RepurposeAiScreen(
    workspace: Workspace,
    isReadOnly: Boolean,
    isAnalyzing: Boolean,
    aiResult: AiRewriteResult?,
    sharedUrl: String? = null,
    onSharedUrlConsumed: () -> Unit = {},
    onAnalyzeUrl: (String, String, String, String, Boolean, String) -> Unit,
    onRepurposeSource: (CachedSourcePost, String, String, Boolean, String) -> Unit,
    onAddSource: (String, String) -> Unit,
    onRemoveSource: (String) -> Unit,
    onSavePromptPreset: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onDeletePromptPreset: (String) -> Unit = {},
    onLoadHistory: (RewriteHistoryEntry) -> Unit = {},
    onDeleteHistory: (String) -> Unit = {},
    onSaveAsTemplate: (String, String, String) -> Unit = { _, _, _ -> },
    onSendToPublisher: (DraftHandoff) -> Unit,
    onMetaQuickAction: (DraftHandoff, Boolean) -> Unit
) {
    var mode by remember { mutableStateOf("url") }
    var language by remember(workspace.id) { mutableStateOf(workspace.defaultLanguage) }
    var tone by remember(workspace.id) { mutableStateOf(workspace.defaultTone) }
    var creditSource by remember { mutableStateOf(true) }
    var customInstructions by remember { mutableStateOf("") }

    // Custom brand voice preset creation
    var showVoiceCreator by remember { mutableStateOf(false) }
    var newVoiceName by remember { mutableStateOf("") }

    var postUrl by remember { mutableStateOf("") }
    var manualCaption by remember { mutableStateOf("") }

    var newSourcePlatform by remember { mutableStateOf("instagram") }
    var newSourceHandle by remember { mutableStateOf("") }
    var activeSourceId by remember(workspace.id) { mutableStateOf(workspace.sources.firstOrNull()?.id) }
    var watchlistPlatformFilter by remember { mutableStateOf("all") }
    var watchlistSort by remember { mutableStateOf("default") }

    var selectedVariantIdx by remember { mutableIntStateOf(0) }
    var selectedTags by remember { mutableStateOf<List<String>>(emptyList()) }
    var showSideBySide by remember { mutableStateOf(false) }

    LaunchedEffect(aiResult) {
        if (aiResult != null) {
            selectedVariantIdx = 0
            selectedTags = aiResult.hashtags.all
        }
    }

    LaunchedEffect(sharedUrl) {
        if (!sharedUrl.isNullOrBlank()) {
            mode = "url"
            postUrl = sharedUrl
            onSharedUrlConsumed()
        }
    }

    val filteredSources = remember(workspace.sources, watchlistPlatformFilter) {
        if (watchlistPlatformFilter == "all") workspace.sources
        else workspace.sources.filter { it.platform.equals(watchlistPlatformFilter, ignoreCase = true) }
    }
    val activeSource = filteredSources.firstOrNull { it.id == activeSourceId } ?: filteredSources.firstOrNull()
    val sortedSourcePosts = remember(activeSource, watchlistSort) {
        val list = activeSource?.cachedPosts.orEmpty()
        when (watchlistSort) {
            "likes" -> list.sortedByDescending { it.likeCount }
            "comments" -> list.sortedByDescending { it.commentsCount }
            else -> list
        }
    }

    fun buildDraft(res: AiRewriteResult) = DraftHandoff(
        caption = res.variants.getOrNull(selectedVariantIdx)?.caption.orEmpty(),
        hashtags = selectedTags,
        overrides = PlatformOverrides(
            xCaption = res.platformReady.xPost,
            youtubeTitle = res.platformReady.youtubeTitle,
            igAltText = res.platformReady.instagramAltText
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Mode Switcher
        item {
            Spacer(Modifier.height(4.dp))
            Text("URL & Source AI", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Paste links, apply brand voice presets, compare drafts & browse rewrite history.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(10.dp))

            // In-app notice that live Gemini AI requires Firebase
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AmberBg,
                border = BorderStroke(1.dp, AmberBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = AmberText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "AI features require Firebase. Sample preview responses are shown until Firebase AI Logic is enabled.",
                        fontSize = 11.sp,
                        color = AmberText,
                        lineHeight = 15.sp
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Surface(shape = RoundedCornerShape(12.dp), color = StudioBorder.copy(alpha = 0.6f)) {
                Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ModeTab(
                        label = "Paste URL",
                        icon = Icons.Filled.Link,
                        selected = mode == "url",
                        onClick = { mode = "url" },
                        modifier = Modifier.weight(1f)
                    )
                    ModeTab(
                        label = "Watch (${workspace.sources.size})",
                        icon = Icons.Filled.People,
                        selected = mode == "watchlist",
                        onClick = { mode = "watchlist" },
                        modifier = Modifier.weight(1f)
                    )
                    ModeTab(
                        label = "History (${workspace.rewriteHistory.size})",
                        icon = Icons.Filled.History,
                        selected = mode == "history",
                        onClick = { mode = "history" },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Shared AI Preferences + Brand Voice Presets
        if (mode != "history") {
            item {
                StudioCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("BRAND VOICE & TONE", style = MaterialTheme.typography.labelSmall)
                            if (!isReadOnly) {
                                TextButton(onClick = { showVoiceCreator = !showVoiceCreator }) {
                                    Text(if (showVoiceCreator) "Hide Save" else "+ Save Voice", fontSize = 11.sp, color = IndigoText)
                                }
                            }
                        }

                        if (workspace.promptPresets.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                workspace.promptPresets.forEach { preset ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = IndigoBg,
                                        border = BorderStroke(1.dp, IndigoBorder),
                                        modifier = Modifier.clickable {
                                            language = preset.language
                                            tone = preset.tone
                                            customInstructions = preset.instruction
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 10.dp, top = 5.dp, bottom = 5.dp, end = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(preset.name, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = IndigoText)
                                            if (!isReadOnly) {
                                                Spacer(Modifier.width(4.dp))
                                                Icon(
                                                    Icons.Filled.DeleteOutline,
                                                    contentDescription = "Delete ${preset.name}",
                                                    tint = IndigoText.copy(alpha = 0.7f),
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clickable { onDeletePromptPreset(preset.id) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (showVoiceCreator && !isReadOnly) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = newVoiceName,
                                    onValueChange = { newVoiceName = it },
                                    label = { Text("Voice Preset Name") },
                                    placeholder = { Text("e.g. Hinglish Punchy") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("voice_preset_name_input")
                                )
                                Button(
                                    onClick = {
                                        onSavePromptPreset(newVoiceName, language, tone, customInstructions)
                                        newVoiceName = ""
                                        showVoiceCreator = false
                                    },
                                    enabled = newVoiceName.isNotBlank(),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = StudioInk),
                                    modifier = Modifier.testTag("save_voice_preset_button")
                                ) {
                                    Text("Save", fontSize = 12.sp)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SimpleDropdown(
                                label = "Language",
                                value = language,
                                options = listOf("English", "Hindi", "Hinglish"),
                                onSelect = { language = it },
                                modifier = Modifier.weight(1f)
                            )
                            SimpleDropdown(
                                label = "Tone",
                                value = tone,
                                options = listOf("Viral & Engaging", "Professional & Formal", "Informative & Crisp", "Casual & Friendly"),
                                onSelect = { tone = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = customInstructions,
                            onValueChange = { customInstructions = it },
                            label = { Text("Custom Instruction") },
                            placeholder = { Text("e.g. End with CTA to follow") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { creditSource = !creditSource }
                        ) {
                            Checkbox(checked = creditSource, onCheckedChange = { creditSource = it })
                            Text("Auto-credit original @source", fontSize = 12.sp, color = StudioInkMuted)
                        }
                    }
                }
            }
        }

        when (mode) {
            "url" -> {
                item {
                    StudioCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = postUrl,
                                onValueChange = { postUrl = it },
                                label = { Text("Post URL") },
                                placeholder = { Text("https://instagram.com/p/...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("ai_url_input")
                            )
                            OutlinedTextField(
                                value = manualCaption,
                                onValueChange = { manualCaption = it },
                                label = { Text("Optional context / caption") },
                                placeholder = { Text("Paste original caption for side-by-side comparison") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onAnalyzeUrl(postUrl, manualCaption, language, tone, creditSource, customInstructions)
                                },
                                enabled = !isAnalyzing && postUrl.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioInk),
                                modifier = Modifier.fillMaxWidth().testTag("analyze_url_button")
                            ) {
                                if (isAnalyzing) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(if (isAnalyzing) "Generating Sample..." else "Analyze & Rewrite (Sample)")
                            }
                        }
                    }
                }
            }
            "watchlist" -> {
                item {
                    StudioCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SimpleDropdown(
                                label = "Source Platform",
                                value = newSourcePlatform,
                                options = listOf("instagram", "youtube", "facebook", "x"),
                                onSelect = { newSourcePlatform = it },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = newSourceHandle,
                                    onValueChange = { newSourceHandle = it },
                                    label = { Text("@handle or URL") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        onAddSource(newSourcePlatform, newSourceHandle)
                                        newSourceHandle = ""
                                    },
                                    enabled = !isReadOnly && newSourceHandle.isNotBlank(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = StudioInk)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Add source", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Platform Filter & Engagement Sort Bar
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("all" to "All", "instagram" to "IG", "youtube" to "YT", "facebook" to "FB", "x" to "X").forEach { (id, lbl) ->
                                val active = watchlistPlatformFilter == id
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) StudioInk else StudioSurface,
                                    border = BorderStroke(1.dp, if (active) StudioInk else StudioBorderStrong),
                                    modifier = Modifier.clickable { watchlistPlatformFilter = id }
                                ) {
                                    Text(
                                        lbl,
                                        fontSize = 11.sp,
                                        color = if (active) Color.White else StudioInkMuted,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            listOf("default" to "Recent", "likes" to "Top Likes", "comments" to "Top Comments").forEach { (id, lbl) ->
                                val active = watchlistSort == id
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) IndigoBg else StudioSurfaceAlt,
                                    border = BorderStroke(1.dp, if (active) IndigoBorder else StudioBorder),
                                    modifier = Modifier.clickable { watchlistSort = id }
                                ) {
                                    Text(
                                        lbl,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) IndigoText else StudioInkMuted,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredSources.isNotEmpty()) {
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            filteredSources.forEach { src ->
                                val selected = activeSource?.id == src.id
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) StudioInk else StudioSurface,
                                    border = BorderStroke(1.dp, if (selected) StudioInk else StudioBorderStrong),
                                    modifier = Modifier.clickable { activeSourceId = src.id }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${src.displayName} (${src.platform.uppercase()})",
                                            fontSize = 11.sp,
                                            color = if (selected) Color.White else StudioInkMuted,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (!isReadOnly) {
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Remove ${src.displayName}",
                                                tint = if (selected) Color.White.copy(alpha = 0.7f) else StudioInkSubtle,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { onRemoveSource(src.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Text(
                            text = "No watched accounts match this platform filter.",
                            fontSize = 12.sp,
                            color = StudioInkSubtle
                        )
                    }
                }

                items(sortedSourcePosts, key = { it.remoteId }) { post ->
                    StudioCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(post.mediaType, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = StudioInkMuted)
                                Text(
                                    "${StudioUtils.formatNum(post.likeCount)} likes • ${StudioUtils.formatNum(post.commentsCount)} comments",
                                    fontSize = 11.sp,
                                    color = StudioInkSubtle
                                )
                            }
                            Text(post.caption, fontSize = 12.sp, color = StudioInkMuted, maxLines = 4, overflow = TextOverflow.Ellipsis)
                            Button(
                                onClick = {
                                    onRepurposeSource(post, language, tone, creditSource, customInstructions)
                                },
                                enabled = !isAnalyzing,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioInk),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy & Sample Rewrite", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
            else -> {
                // Rewrite History Tab
                if (workspace.rewriteHistory.isEmpty()) {
                    item {
                        StudioCard {
                            Text(
                                text = "No saved rewrites yet. Analyze a URL or repurpose a watchlist post to save history here.",
                                fontSize = 12.sp,
                                color = StudioInkSubtle,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    items(workspace.rewriteHistory, key = { it.id }) { entry ->
                        StudioCard {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${entry.sourcePlatform.uppercase()} • ${entry.tone}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = StudioInk
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(entry.createdAt.take(10), fontSize = 10.sp, color = StudioInkFaint)
                                        if (!isReadOnly) {
                                            IconButton(onClick = { onDeleteHistory(entry.id) }) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete history item", tint = RedSolid, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                                Text(entry.selectedVariantCaption, fontSize = 12.sp, color = StudioInkMuted, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onLoadHistory(entry) },
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Open / Compare", fontSize = 11.sp, color = StudioInk)
                                    }
                                    Button(
                                        onClick = {
                                            onSendToPublisher(
                                                DraftHandoff(
                                                    caption = entry.selectedVariantCaption,
                                                    hashtags = entry.hashtags,
                                                    overrides = PlatformOverrides(
                                                        xCaption = entry.xPost,
                                                        youtubeTitle = entry.youtubeTitle,
                                                        igAltText = entry.igAltText
                                                    )
                                                )
                                            )
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = StudioInk)
                                    ) {
                                        Text("Use in Publisher", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Prepared Output Card (with Side-by-Side Comparison & Save as Template)
        if (aiResult != null) {
            item {
                val activeVariantCaption = aiResult.variants.getOrNull(selectedVariantIdx)?.caption.orEmpty()
                StudioCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Prepared Content Ready", style = MaterialTheme.typography.titleMedium)
                                Text(aiResult.visualSummary, fontSize = 11.sp, color = StudioInkSubtle)
                                Text("Best window: ${aiResult.bestTimeTip}", fontSize = 11.sp, color = StudioInkMuted, fontWeight = FontWeight.Medium)
                            }
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = EmeraldBg,
                                border = BorderStroke(1.dp, EmeraldBorder)
                            ) {
                                Text(
                                    text = "SAMPLE",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // Comparison Toggle
                        if (aiResult.originalCaption.isNotBlank()) {
                            OutlinedButton(
                                onClick = { showSideBySide = !showSideBySide },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, StudioBorderStrong),
                                modifier = Modifier.testTag("toggle_compare_button")
                            ) {
                                Icon(Icons.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(15.dp), tint = StudioInk)
                                Spacer(Modifier.width(5.dp))
                                Text(if (showSideBySide) "Hide Comparison" else "Compare Original vs Rewritten", fontSize = 11.sp, color = StudioInk)
                            }
                        }

                        if (showSideBySide && aiResult.originalCaption.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = StudioSurfaceAlt,
                                    border = BorderStroke(1.dp, StudioBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("ORIGINAL", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = StudioInkFaint)
                                        Text(aiResult.originalCaption, fontSize = 11.sp, color = StudioInkMuted, lineHeight = 15.sp)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = EmeraldBg,
                                    border = BorderStroke(1.dp, EmeraldBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("REWRITTEN", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = EmeraldText)
                                        Text(activeVariantCaption, fontSize = 11.sp, color = StudioInk, lineHeight = 15.sp)
                                    }
                                }
                            }
                        }

                        // Variants
                        aiResult.variants.forEachIndexed { idx, v ->
                            val selected = idx == selectedVariantIdx
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) StudioSurfaceAlt else StudioSurface,
                                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) StudioInk else StudioBorder),
                                modifier = Modifier.fillMaxWidth().clickable { selectedVariantIdx = idx }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(v.style, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = StudioInk)
                                    Spacer(Modifier.height(4.dp))
                                    Text(v.caption, fontSize = 12.sp, color = StudioInkMuted, lineHeight = 17.sp)
                                }
                            }
                        }

                        // Smart Hashtags
                        Text("SMART HASHTAGS (${selectedTags.size} selected)", style = MaterialTheme.typography.labelSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            aiResult.hashtags.all.forEach { tag ->
                                val active = tag in selectedTags
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) StudioInk else StudioSurface,
                                    border = BorderStroke(1.dp, if (active) StudioInk else StudioBorder),
                                    modifier = Modifier.clickable {
                                        selectedTags = if (active) selectedTags - tag else selectedTags + tag
                                    }
                                ) {
                                    Text(
                                        text = tag,
                                        fontSize = 11.sp,
                                        color = if (active) Color.White else StudioInkSubtle,
                                        textDecoration = if (active) TextDecoration.None else TextDecoration.LineThrough,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        // Platform Snippets
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StudioSurfaceAlt,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("X Ready Copy: ${aiResult.platformReady.xPost}", fontSize = 11.sp, color = StudioInkMuted)
                                Text("YT Title: ${aiResult.platformReady.youtubeTitle}", fontSize = 11.sp, color = StudioInkMuted)
                                Text("IG Alt: ${aiResult.platformReady.instagramAltText}", fontSize = 11.sp, color = StudioInkSubtle)
                            }
                        }

                        HorizontalDivider(color = StudioBorder)

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val title = "AI Rewrite (${tone.take(18)})"
                                    onSaveAsTemplate(title, activeVariantCaption, selectedTags.joinToString(" "))
                                },
                                enabled = !isReadOnly && activeVariantCaption.isNotBlank(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("save_rewrite_template_button")
                            ) {
                                Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(14.dp), tint = IndigoText)
                                Spacer(Modifier.width(4.dp))
                                Text("Save Template", fontSize = 12.sp, color = IndigoText)
                            }
                            OutlinedButton(
                                onClick = { onSendToPublisher(buildDraft(aiResult)) },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Edit in Publisher", fontSize = 12.sp, color = StudioInk)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp), tint = StudioInk)
                            }
                            Button(
                                onClick = { onMetaQuickAction(buildDraft(aiResult), true) },
                                enabled = !isReadOnly,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSolid)
                            ) {
                                Text("Auto-Queue IG+FB", fontSize = 12.sp)
                            }
                            Button(
                                onClick = { onMetaQuickAction(buildDraft(aiResult), false) },
                                enabled = !isReadOnly,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioInk)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("1-Click Publish IG+FB", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun ModeTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (selected) StudioSurface else Color.Transparent,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) StudioInk else StudioInkMuted, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = if (selected) StudioInk else StudioInkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleDropdown(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }, modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, fontSize = 11.sp) },
            textStyle = MaterialTheme.typography.bodySmall.copy(color = StudioInk),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().menuAnchor()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(StudioSurface)
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt, fontSize = 12.sp) },
                    onClick = { onSelect(opt); expanded = false }
                )
            }
        }
    }
}
