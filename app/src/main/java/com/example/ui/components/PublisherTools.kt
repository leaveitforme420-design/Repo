package com.example.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.testTag
import coil.compose.AsyncImage
import com.example.data.MediaPreFlight
import com.example.model.CaptionTemplate
import com.example.model.HashtagPack
import com.example.model.MediaItem
import com.example.ui.theme.AmberSolid
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.FbBlue
import com.example.ui.theme.IgPink
import com.example.ui.theme.RedSolid
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkFaint
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioInkSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceAlt
import com.example.ui.theme.YtRed

@Composable
fun PlatformCharacterCountBars(
    fullCaption: String,
    xCustomText: String,
    ytTitle: String,
    modifier: Modifier = Modifier
) {
    val igCount = fullCaption.length
    val fbCount = fullCaption.length
    val xCount = xCustomText.ifBlank { fullCaption }.length
    val ytCount = ytTitle.ifBlank { fullCaption.take(100) }.length

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = StudioSurfaceAlt,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("PLATFORM CHARACTER LIMITS", style = MaterialTheme.typography.labelSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CharBar("X", xCount, 280, StudioInk, Modifier.weight(1f))
                CharBar("YT Title", ytCount, 100, YtRed, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CharBar("Instagram", igCount, 2200, IgPink, Modifier.weight(1f))
                CharBar("Facebook", fbCount, 63206, FbBlue, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CharBar(
    label: String,
    count: Int,
    limit: Int,
    baseColor: Color,
    modifier: Modifier = Modifier
) {
    val ratio = (count.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
    val barColor by animateColorAsState(
        targetValue = when {
            count > limit -> RedSolid
            ratio >= 0.85f -> AmberSolid
            count == 0 -> StudioBorder
            else -> baseColor
        },
        label = "charBarColor"
    )
    val labelColor = if (count > limit) RedSolid else StudioInkMuted

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = labelColor)
            Text(
                text = "$count/$limit",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = if (count > limit) RedSolid else StudioInkSubtle
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(StudioBorder.copy(alpha = 0.7f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceAtLeast(if (count > 0) 0.03f else 0f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TemplatesAndPacksSheet(
    templates: List<CaptionTemplate>,
    packs: List<HashtagPack>,
    isReadOnly: Boolean,
    initialCaptionForNew: String,
    initialTagsForNew: String,
    onApplyTemplate: (CaptionTemplate) -> Unit,
    onApplyPack: (HashtagPack) -> Unit,
    onSaveTemplate: (String, String, String) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onSavePack: (String, String) -> Unit,
    onDeletePack: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by remember { mutableStateOf("templates") }
    var showCreate by remember { mutableStateOf(false) }

    var newTplTitle by remember { mutableStateOf("") }
    var newTplBody by remember(initialCaptionForNew) { mutableStateOf(initialCaptionForNew) }
    var newTplTags by remember(initialTagsForNew) { mutableStateOf(initialTagsForNew) }

    var newPackName by remember { mutableStateOf("") }
    var newPackTags by remember(initialTagsForNew) { mutableStateOf(initialTagsForNew) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Templates & Hashtag Packs", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                }
            }

            // Segmented Switch
            Surface(shape = RoundedCornerShape(10.dp), color = StudioSurfaceAlt) {
                Row(modifier = Modifier.padding(4.dp).fillMaxWidth()) {
                    listOf(
                        Triple("templates", "Templates (${templates.size})", Icons.Filled.Description),
                        Triple("packs", "Hashtag Packs (${packs.size})", Icons.Filled.Tag)
                    ).forEach { (id, lbl, icon) ->
                        val active = tab == id
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = if (active) StudioSurface else Color.Transparent,
                            modifier = Modifier.weight(1f).clickable { tab = id; showCreate = false }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = if (active) StudioInk else StudioInkMuted)
                                Spacer(Modifier.width(4.dp))
                                Text(lbl, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = if (active) StudioInk else StudioInkMuted)
                            }
                        }
                    }
                }
            }

            if (!isReadOnly) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StudioSurfaceAlt,
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier.fillMaxWidth().clickable { showCreate = !showCreate }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = StudioInk)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (showCreate) "Hide Creator Form" else if (tab == "templates") "New Caption Template" else "New Hashtag Pack",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StudioInk
                        )
                    }
                }
            }

            if (showCreate && tab == "templates") {
                StudioCard {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newTplTitle,
                            onValueChange = { newTplTitle = it },
                            label = { Text("Template Title") },
                            placeholder = { Text("e.g. Weekly Recap") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newTplBody,
                            onValueChange = { newTplBody = it },
                            label = { Text("Caption Body") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newTplTags,
                            onValueChange = { newTplTags = it },
                            label = { Text("Default Hashtags (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onSaveTemplate(newTplTitle, newTplBody, newTplTags)
                                newTplTitle = ""
                                showCreate = false
                            },
                            enabled = newTplTitle.isNotBlank() && newTplBody.isNotBlank(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StudioInk),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Save Template", fontSize = 12.sp) }
                    }
                }
            }

            if (showCreate && tab == "packs") {
                StudioCard {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newPackName,
                            onValueChange = { newPackName = it },
                            label = { Text("Pack Name") },
                            placeholder = { Text("e.g. Tech News") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newPackTags,
                            onValueChange = { newPackTags = it },
                            label = { Text("Hashtags (space or comma separated)") },
                            placeholder = { Text("#tech #ai #android") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onSavePack(newPackName, newPackTags)
                                newPackName = ""
                                showCreate = false
                            },
                            enabled = newPackName.isNotBlank() && newPackTags.isNotBlank(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StudioInk),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Save Hashtag Pack", fontSize = 12.sp) }
                    }
                }
            }

            HorizontalDivider(color = StudioBorder)

            if (tab == "templates") {
                if (templates.isEmpty()) {
                    Text("No caption templates saved yet.", fontSize = 12.sp, color = StudioInkFaint, modifier = Modifier.padding(vertical = 12.dp))
                } else {
                    templates.forEach { tpl ->
                        StudioCard {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(tpl.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    if (!isReadOnly) {
                                        IconButton(onClick = { onDeleteTemplate(tpl.id) }) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = StudioInkSubtle, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                Text(tpl.body, fontSize = 12.sp, color = StudioInkMuted, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                if (tpl.defaultHashtags.isNotEmpty()) {
                                    Text(tpl.defaultHashtags.joinToString(" "), fontSize = 11.sp, color = EmeraldSolid)
                                }
                                Button(
                                    onClick = { onApplyTemplate(tpl); onDismiss() },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = StudioInk),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Insert Template", fontSize = 12.sp) }
                            }
                        }
                    }
                }
            } else {
                if (packs.isEmpty()) {
                    Text("No hashtag packs saved yet.", fontSize = 12.sp, color = StudioInkFaint, modifier = Modifier.padding(vertical = 12.dp))
                } else {
                    packs.forEach { pack ->
                        StudioCard {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(pack.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    if (!isReadOnly) {
                                        IconButton(onClick = { onDeletePack(pack.id) }) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = StudioInkSubtle, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    pack.hashtags.forEach { tag ->
                                        Surface(shape = RoundedCornerShape(999.dp), color = StudioSurfaceAlt) {
                                            Text(tag, fontSize = 11.sp, color = StudioInkMuted, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                        }
                                    }
                                }
                                Button(
                                    onClick = { onApplyPack(pack); onDismiss() },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = StudioInk),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Append Pack (${pack.hashtags.size} tags)", fontSize = 12.sp) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MediaAspectRatioDialog(
    item: MediaItem,
    defaultWatermarkText: String = "",
    isProcessing: Boolean,
    onApply: (MediaPreFlight.AspectPreset, MediaPreFlight.FitMode) -> Unit,
    onApplyWatermark: (String, MediaPreFlight.WatermarkPosition) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    var toolTab by remember { mutableStateOf("crop") }
    var selectedPreset by remember { mutableStateOf(MediaPreFlight.AspectPreset.PORTRAIT) }
    var fitMode by remember { mutableStateOf(MediaPreFlight.FitMode.CENTER_CROP) }
    var watermarkText by remember(defaultWatermarkText) { mutableStateOf(defaultWatermarkText) }
    var watermarkPos by remember { mutableStateOf(MediaPreFlight.WatermarkPosition.BOTTOM_RIGHT) }

    Dialog(onDismissRequest = { if (!isProcessing) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Crop, contentDescription = null, modifier = Modifier.size(18.dp), tint = StudioInk)
                        Spacer(Modifier.width(6.dp))
                        Text("Image Studio", style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = onDismiss, enabled = !isProcessing) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                    }
                }

                // Crop vs Watermark tab switch
                Surface(shape = RoundedCornerShape(10.dp), color = StudioSurfaceAlt) {
                    Row(modifier = Modifier.padding(4.dp).fillMaxWidth()) {
                        listOf("crop" to "Crop / Fit Ratio", "watermark" to "Brand Watermark").forEach { (id, lbl) ->
                            val active = toolTab == id
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = if (active) StudioSurface else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(enabled = !isProcessing) { toolTab = id }
                            ) {
                                Text(
                                    text = lbl,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) StudioInk else StudioInkMuted,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp).fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // Live Preview Container
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioSurfaceAlt),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .padding(10.dp)
                            .fillMaxHeight()
                            .let { mod ->
                                if (toolTab == "crop") {
                                    mod.aspectRatio(selectedPreset.ratio, matchHeightConstraintsFirst = selectedPreset.ratio <= 1.2f)
                                } else mod.fillMaxWidth()
                            }
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                    ) {
                        AsyncImage(
                            model = item.localUri,
                            contentDescription = item.name,
                            contentScale = if (toolTab == "crop" && fitMode == MediaPreFlight.FitMode.CENTER_CROP) {
                                ContentScale.Crop
                            } else {
                                ContentScale.Fit
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        if (toolTab == "watermark" && watermarkText.isNotBlank()) {
                            val align = when (watermarkPos) {
                                MediaPreFlight.WatermarkPosition.TOP_LEFT -> Alignment.TopStart
                                MediaPreFlight.WatermarkPosition.TOP_RIGHT -> Alignment.TopEnd
                                MediaPreFlight.WatermarkPosition.BOTTOM_LEFT -> Alignment.BottomStart
                                MediaPreFlight.WatermarkPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xB0171717),
                                modifier = Modifier.align(align).padding(8.dp)
                            ) {
                                Text(
                                    text = watermarkText.trim(),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                if (toolTab == "crop") {
                    if (item.width > 0 && item.height > 0) {
                        Text(
                            text = "Original: ${item.width} × ${item.height} px • ${if (item.instagramAspectSafe) "IG safe" else "Outside IG ratio"}",
                            fontSize = 11.sp,
                            color = StudioInkSubtle
                        )
                    }

                    Surface(shape = RoundedCornerShape(10.dp), color = StudioSurfaceAlt) {
                        Row(modifier = Modifier.padding(4.dp).fillMaxWidth()) {
                            listOf(
                                MediaPreFlight.FitMode.CENTER_CROP to "Center Crop",
                                MediaPreFlight.FitMode.WHITE_FIT to "White-Border Fit"
                            ).forEach { (mode, label) ->
                                val active = fitMode == mode
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = if (active) StudioSurface else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(enabled = !isProcessing) { fitMode = mode }
                                        .testTag("fit_mode_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) StudioInk else StudioInkMuted,
                                        modifier = Modifier.padding(vertical = 8.dp).fillMaxWidth(),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MediaPreFlight.AspectPreset.entries.forEach { preset ->
                            val active = selectedPreset == preset
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) StudioInk else StudioSurfaceAlt,
                                border = BorderStroke(1.dp, if (active) StudioInk else StudioBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(enabled = !isProcessing) { selectedPreset = preset }
                                    .testTag("aspect_preset_${preset.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = preset.label.substringBefore(' '),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White else StudioInk
                                    )
                                    Text(
                                        text = preset.label.substringAfter(' '),
                                        fontSize = 10.sp,
                                        color = if (active) Color.White.copy(alpha = 0.78f) else StudioInkSubtle
                                    )
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = watermarkText,
                        onValueChange = { watermarkText = it.take(36) },
                        label = { Text("Brand Watermark Text") },
                        placeholder = { Text("@yourbrand") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("watermark_text_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MediaPreFlight.WatermarkPosition.entries.forEach { pos ->
                            val active = watermarkPos == pos
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) StudioInk else StudioSurfaceAlt,
                                border = BorderStroke(1.dp, if (active) StudioInk else StudioBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(enabled = !isProcessing) { watermarkPos = pos }
                            ) {
                                Text(
                                    text = pos.label.replace("Bottom ", "B-").replace("Top ", "T-"),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) Color.White else StudioInkMuted,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp).fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isProcessing,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", fontSize = 12.sp, color = StudioInk)
                    }
                    Button(
                        onClick = {
                            if (toolTab == "crop") onApply(selectedPreset, fitMode)
                            else onApplyWatermark(watermarkText, watermarkPos)
                        },
                        enabled = !isProcessing && (toolTab == "crop" || watermarkText.isNotBlank()),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StudioInk),
                        modifier = Modifier.weight(1f).testTag("apply_aspect_preset_button")
                    ) {
                        if (isProcessing) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            if (isProcessing) "Applying..."
                            else if (toolTab == "crop") "Apply Preset"
                            else "Stamp Text",
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
