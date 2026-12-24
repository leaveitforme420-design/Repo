package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StudioUtils
import com.example.model.PlatformType
import com.example.model.Workspace
import com.example.ui.components.PlatformAvatar
import com.example.ui.components.PlatformBadge
import com.example.ui.components.StudioCard
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.EmeraldText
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
import com.example.ui.theme.YtRedBg
import com.example.ui.theme.YtRedBorder

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConnectedAccountsScreen(
    workspace: Workspace,
    isReadOnly: Boolean,
    onConnectAccount: (PlatformType, String, String, Long) -> Unit,
    onDisconnectAccount: (String) -> Unit,
    onReadOnlyWarning: () -> Unit
) {
    var connectModalPlatform by remember { mutableStateOf<PlatformType?>(null) }
    var showBridgeChecklist by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            Text("Connected Accounts", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Workspace: ${workspace.name} • ${workspace.accounts.size} active profiles",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { if (isReadOnly) onReadOnlyWarning() else connectModalPlatform = PlatformType.INSTAGRAM },
                    enabled = !isReadOnly,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioInk),
                    modifier = Modifier.testTag("connect_meta_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Connect FB & IG", fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = { if (isReadOnly) onReadOnlyWarning() else connectModalPlatform = PlatformType.X },
                    enabled = !isReadOnly,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StudioBorderStrong),
                    modifier = Modifier.testTag("connect_x_button")
                ) {
                    Text("+ Connect X", fontSize = 12.sp, color = StudioInk)
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = YtRedBg,
                    border = BorderStroke(1.dp, YtRedBorder),
                    modifier = Modifier
                        .clickable(enabled = !isReadOnly) {
                            if (isReadOnly) onReadOnlyWarning() else connectModalPlatform = PlatformType.YOUTUBE
                        }
                        .testTag("connect_youtube_button")
                ) {
                    Text(
                        text = "+ Connect YouTube",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isReadOnly) StudioInkFaint else YtRed,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }
        }

        // Collapsible API & Cloud Run Bridge Checklist
        item {
            StudioCard {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showBridgeChecklist = !showBridgeChecklist }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = EmeraldSolid, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "API & Cloud Run Bridge Checklist (v27.0 • X PKCE • YT v3)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = StudioInk
                            )
                        }
                        Icon(
                            imageVector = if (showBridgeChecklist) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Toggle checklist",
                            tint = StudioInkSubtle
                        )
                    }
                    AnimatedVisibility(visible = showBridgeChecklist) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 14.dp)) {
                            HorizontalDivider(color = StudioBorder)
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                BridgeTile(
                                    title = "Meta Graph API v27.0",
                                    desc = "Scopes: pages_manage_posts, instagram_content_publish, instagram_manage_insights, read_insights."
                                )
                                BridgeTile(
                                    title = "X API v2 (OAuth 2.0 PKCE)",
                                    desc = "Scopes: tweet.write, media.write, offline.access with coalesced refresh rotation."
                                )
                                BridgeTile(
                                    title = "YouTube Data API v3",
                                    desc = "Resumable upload via youtube.upload. Bridge: ${workspace.backendApiUrl.ifBlank { "Offline Studio Mode" }}"
                                )
                            }
                        }
                    }
                }
            }
        }

        if (workspace.accounts.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioBorderStrong),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No social accounts connected", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Tap a button above to connect Instagram, Facebook Pages, X, or YouTube.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        } else {
            items(workspace.accounts, key = { it.id }) { acc ->
                StudioCard {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlatformAvatar(acc.platformType, size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = acc.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                PlatformBadge(acc.platformType)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${acc.username} • ${StudioUtils.formatNum(acc.followersCount)} followers",
                                fontSize = 12.sp,
                                color = StudioInkSubtle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = acc.tokenHealth,
                                fontSize = 11.sp,
                                color = EmeraldText,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        IconButton(
                            onClick = { onDisconnectAccount(acc.id) },
                            enabled = !isReadOnly,
                            modifier = Modifier.testTag("disconnect_${acc.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Disconnect ${acc.displayName}",
                                tint = if (isReadOnly) StudioInkFaint else StudioInkSubtle,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }

    connectModalPlatform?.let { initialPlatform ->
        ConnectAccountDialog(
            initialPlatform = initialPlatform,
            onDismiss = { connectModalPlatform = null },
            onSubmit = { platform, name, handle, followers ->
                onConnectAccount(platform, name, handle, followers)
                connectModalPlatform = null
            }
        )
    }
}

@Composable
private fun BridgeTile(title: String, desc: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = StudioSurfaceAlt,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = StudioInk)
            Spacer(Modifier.height(2.dp))
            Text(desc, fontSize = 11.sp, color = StudioInkMuted, lineHeight = 15.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConnectAccountDialog(
    initialPlatform: PlatformType,
    onDismiss: () -> Unit,
    onSubmit: (PlatformType, String, String, Long) -> Unit
) {
    var platform by remember { mutableStateOf(initialPlatform) }
    var expanded by remember { mutableStateOf(false) }
    var displayName by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    var followers by remember { mutableStateOf("12500") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = { Text("Connect Social Account", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(
                        value = platform.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Platform") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.background(StudioSurface)
                    ) {
                        PlatformType.entries.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(p.label, fontSize = 13.sp) },
                                onClick = {
                                    platform = p
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name") },
                    placeholder = { Text("e.g. Study Hub Media") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it },
                    label = { Text("Account URL or @handle") },
                    placeholder = { Text("@studyhubmedia") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = followers,
                    onValueChange = { followers = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Followers Count") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(platform, displayName, handle, followers.toLongOrNull() ?: 0L) },
                enabled = displayName.isNotBlank() && handle.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = StudioInk)
            ) {
                Text("Connect")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
