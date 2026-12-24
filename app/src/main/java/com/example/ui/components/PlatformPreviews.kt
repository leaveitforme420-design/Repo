package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.ThumbUpOffAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.MediaItem
import com.example.model.PlatformType
import com.example.model.SocialAccount
import com.example.ui.theme.CodeBg
import com.example.ui.theme.CodeText
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkFaint
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioInkSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceAlt

@Composable
fun LivePlatformPreviewCard(
    accounts: List<SocialAccount>,
    selectedIds: Set<String>,
    workspaceName: String,
    fullCaption: String,
    xCaption: String,
    ytTitle: String,
    ytPrivacy: String,
    media: List<MediaItem>,
    igFirstComment: String = ""
) {
    var previewPlatform by remember { mutableStateOf(PlatformType.INSTAGRAM) }
    var igMode by remember { mutableStateOf("feed") }

    val previewAcc = accounts.firstOrNull { it.id in selectedIds && it.platformType == previewPlatform }
        ?: accounts.firstOrNull { it.platformType == previewPlatform }
    val displayName = previewAcc?.displayName ?: workspaceName
    val username = previewAcc?.username ?: "@yourbrand"
    val firstMedia = media.firstOrNull()

    StudioCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Live Platform Preview", style = MaterialTheme.typography.titleSmall)
                if (previewPlatform == PlatformType.INSTAGRAM) {
                    Surface(shape = RoundedCornerShape(8.dp), color = StudioSurfaceAlt) {
                        Row(modifier = Modifier.padding(2.dp)) {
                            listOf("feed" to "Feed", "reel" to "Reel").forEach { (id, label) ->
                                val active = igMode == id
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (active) StudioSurface else Color.Transparent,
                                    modifier = Modifier.clickable { igMode = id }
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (active) StudioInk else StudioInkSubtle,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PlatformType.entries.forEach { p ->
                    val active = previewPlatform == p
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) StudioInk else StudioSurfaceAlt,
                        modifier = Modifier.clickable { previewPlatform = p }
                    ) {
                        Text(
                            text = p.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (active) Color.White else StudioInkMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            HorizontalDivider(color = StudioBorder)

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                when (previewPlatform) {
                    PlatformType.INSTAGRAM -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StudioBorder),
                            color = StudioSurface,
                            modifier = Modifier.widthIn(max = if (igMode == "reel") 220.dp else 320.dp).fillMaxWidth()
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(username, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Icon(Icons.Filled.MoreHoriz, contentDescription = null, tint = StudioInkFaint, modifier = Modifier.size(16.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(if (igMode == "reel") 9f / 16f else 1f)
                                        .background(if (igMode == "reel") StudioInk else StudioSurfaceAlt),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MediaPreviewBox(firstMedia, "Media preview")
                                }
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Icon(Icons.Filled.FavoriteBorder, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                        Icon(Icons.Filled.BookmarkBorder, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        text = buildAnnotatedString {
                                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("$username ") }
                                            append(fullCaption.ifBlank { "Your caption preview..." })
                                        },
                                        fontSize = 12.sp,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 16.sp
                                    )
                                    if (igFirstComment.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = StudioSurfaceAlt,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = buildAnnotatedString {
                                                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = StudioInkMuted)) { append("First comment • ") }
                                                    withStyle(SpanStyle(color = StudioInkSubtle)) { append(igFirstComment) }
                                                },
                                                fontSize = 10.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    PlatformType.FACEBOOK -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StudioBorder),
                            color = StudioSurface,
                            modifier = Modifier.widthIn(max = 330.dp).fillMaxWidth()
                        ) {
                            Column {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(displayName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Just now • ", fontSize = 10.sp, color = StudioInkFaint)
                                        Icon(Icons.Filled.Public, contentDescription = null, tint = StudioInkFaint, modifier = Modifier.size(11.dp))
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = fullCaption.ifBlank { "Your Facebook Page update..." },
                                        fontSize = 12.sp,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (firstMedia != null) {
                                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(StudioSurfaceAlt)) {
                                        MediaPreviewBox(firstMedia, "Media")
                                    }
                                }
                                HorizontalDivider(color = StudioBorder)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    MiniAction(Icons.Filled.ThumbUpOffAlt, "Like")
                                    MiniAction(Icons.Outlined.ChatBubbleOutline, "Comment")
                                    MiniAction(Icons.Filled.Repeat, "Share")
                                }
                            }
                        }
                    }
                    PlatformType.X -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StudioBorder),
                            color = StudioSurface,
                            modifier = Modifier.widthIn(max = 330.dp).fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("$displayName ") }
                                        withStyle(SpanStyle(color = StudioInkSubtle)) { append("$username · now") }
                                    },
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = xCaption.ifBlank { fullCaption }.ifBlank { "Your X post preview..." }.take(280),
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                                if (firstMedia != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(StudioSurfaceAlt)
                                    ) {
                                        MediaPreviewBox(firstMedia, "Media")
                                    }
                                }
                            }
                        }
                    }
                    PlatformType.YOUTUBE -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StudioBorder),
                            color = StudioSurface,
                            modifier = Modifier.widthIn(max = 330.dp).fillMaxWidth()
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(StudioInk),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (firstMedia?.type == "video") {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = "Video", tint = Color.White, modifier = Modifier.size(40.dp))
                                    } else {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = "Attach video", tint = StudioInkSubtle, modifier = Modifier.size(36.dp))
                                    }
                                }
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = ytTitle.ifBlank { fullCaption.take(70) }.ifBlank { "YouTube Video Title" },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text("$displayName • $ytPrivacy", fontSize = 11.sp, color = StudioInkSubtle)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaPreviewBox(media: MediaItem?, fallbackLabel: String) {
    if (media != null && media.type == "image" && media.localUri.isNotBlank()) {
        AsyncImage(
            model = media.localUri,
            contentDescription = media.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    } else if (media != null && media.type == "video") {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
            Text(media.name, fontSize = 10.sp, color = StudioInkFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        Text(fallbackLabel, fontSize = 11.sp, color = StudioInkFaint)
    }
}

@Composable
private fun MiniAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = StudioInkSubtle, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 11.sp, color = StudioInkSubtle)
    }
}

@Composable
fun ApiPayloadDialog(
    payloadJson: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("API Payload (v27.0 / X v2 / YT)", style = MaterialTheme.typography.titleSmall)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                }
            }
        },
        text = {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CodeBg,
                modifier = Modifier.fillMaxWidth().height(320.dp)
            ) {
                Box(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(
                        text = payloadJson,
                        color = CodeText,
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        },
        confirmButton = {}
    )
}
