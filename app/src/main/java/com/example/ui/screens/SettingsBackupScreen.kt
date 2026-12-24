package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PostReminderScheduler
import com.example.data.StudioUtils
import com.example.model.Workspace
import com.example.model.WorkspaceRole
import com.example.ui.components.StudioCard
import com.example.ui.components.WorkspaceQrSyncDialog
import com.example.ui.theme.AmberBg
import com.example.ui.theme.AmberBorder
import com.example.ui.theme.AmberText
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.RedSolid
import com.example.ui.theme.RedText
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderStrong
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioInkSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceAlt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsBackupScreen(
    workspace: Workspace,
    role: WorkspaceRole,
    canDeleteWorkspace: Boolean,
    isTestingBridge: Boolean,
    onChangeRole: (WorkspaceRole) -> Unit,
    onRenameWorkspace: (String) -> Unit,
    onDeleteWorkspace: () -> Unit,
    onSavePreset: (String, List<String>, String) -> Unit,
    onDeletePreset: (String) -> Unit,
    onInviteMember: (String, String) -> Unit,
    onCancelInvite: (String) -> Unit,
    onRestoreBackup: (StudioUtils.ParsedBackup, Boolean) -> Unit,
    onSaveAndTestBackendUrl: (String) -> Unit,
    onTestReminder: () -> Unit,
    onShowMessage: (Boolean, String) -> Unit,
    onImportQrWorkspace: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val sharedUrl = stringResource(R.string.shared_app_url)
    val isOwner = role == WorkspaceRole.OWNER
    val isReadOnly = role == WorkspaceRole.VIEWER

    var workspaceNameInput by remember(workspace.id, workspace.name) { mutableStateOf(workspace.name) }
    var showDeleteWsDialog by remember { mutableStateOf(false) }
    var showQrSyncDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onTestReminder()
    }

    var presetName by remember { mutableStateOf("") }
    var presetAccIds by remember(workspace.id) { mutableStateOf(emptySet<String>()) }
    var presetTags by remember { mutableStateOf("") }

    var inviteEmail by remember { mutableStateOf("") }
    var inviteRole by remember { mutableStateOf("editor") }
    var inviteRoleExpanded by remember { mutableStateOf(false) }

    var parsedBackup by remember { mutableStateOf<StudioUtils.ParsedBackup?>(null) }
    var convertPastToDraft by remember { mutableStateOf(true) }

    var backendUrl by remember(workspace.id, workspace.backendApiUrl) { mutableStateOf(workspace.backendApiUrl) }
    val accountMap = remember(workspace.accounts) { workspace.accounts.associateBy { it.id } }

    // SAF JSON Export Launcher
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val json = StudioUtils.buildBackupJson(workspace)
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            }.onSuccess {
                onShowMessage(true, "Saved portable JSON backup (zero OAuth tokens included).")
            }.onFailure {
                onShowMessage(false, "Export failed: ${it.message}")
            }
        }
    }

    // SAF JSON Restore Launcher
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.mapCatching { raw ->
                StudioUtils.parseAndValidateBackup(raw).getOrThrow()
            }.onSuccess { backup ->
                parsedBackup = backup
            }.onFailure { err ->
                parsedBackup = null
                onShowMessage(false, "Invalid backup file: ${err.message}")
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Role Simulator
        item {
            Spacer(Modifier.height(4.dp))
            Text("Presets & Backup", style = MaterialTheme.typography.headlineSmall)
            Text(
                "RBAC role simulator, custom presets, Cloud Run bridge & JSON backup.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioBorder)
            ) {
                Row(
                    modifier = Modifier.padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Role:", fontSize = 11.sp, color = StudioInkSubtle, modifier = Modifier.padding(horizontal = 6.dp))
                    WorkspaceRole.entries.forEach { r ->
                        val active = r == role
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) StudioInk else Color.Transparent,
                            modifier = Modifier
                                .clickable { onChangeRole(r) }
                                .testTag("role_${r.id}")
                        ) {
                            Text(
                                text = r.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (active) Color.White else StudioInkMuted,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // 0. Share App / Open on Other Device or Web
        item {
            StudioCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share App / Open on Other Device", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        "Open CrossPost Studio on another phone, tablet, or desktop web browser.",
                        fontSize = 11.sp,
                        color = StudioInkSubtle
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StudioSurfaceAlt,
                        border = BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = sharedUrl,
                            fontSize = 11.sp,
                            color = StudioInkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "CrossPost Studio")
                                    putExtra(Intent.EXTRA_TEXT, "Open CrossPost Studio on any device or browser: $sharedUrl")
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share CrossPost Studio"))
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StudioInk),
                            modifier = Modifier.testTag("share_app_link_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share Link", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("CrossPost Studio Link", sharedUrl))
                                onShowMessage(true, "App link copied to clipboard.")
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("copy_app_link_button")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp), tint = StudioInk)
                            Spacer(Modifier.width(4.dp))
                            Text("Copy Link", fontSize = 12.sp, color = StudioInk)
                        }
                        OutlinedButton(
                            onClick = { showQrSyncDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, StudioInk),
                            modifier = Modifier.testTag("open_qr_sync_button")
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(15.dp), tint = StudioInk)
                            Spacer(Modifier.width(4.dp))
                            Text("QR Workspace Sync", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = StudioInk)
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(sharedUrl)))
                                }.onFailure {
                                    onShowMessage(false, "Could not open browser: ${it.message}")
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("open_web_button")
                        ) {
                            Icon(Icons.Filled.OpenInBrowser, contentDescription = null, modifier = Modifier.size(14.dp), tint = StudioInk)
                            Spacer(Modifier.width(4.dp))
                            Text("Open in Web", fontSize = 12.sp, color = StudioInk)
                        }
                    }
                }
            }
        }

        // 0b. Workspace Management (Rename / Delete) & Reminders
        item {
            StudioCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Workspace Settings & Alerts", style = MaterialTheme.typography.titleSmall)
                    }
                    OutlinedTextField(
                        value = workspaceNameInput,
                        onValueChange = { workspaceNameInput = it },
                        label = { Text("Workspace Name") },
                        enabled = isOwner,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("workspace_rename_input")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onRenameWorkspace(workspaceNameInput) },
                            enabled = isOwner && workspaceNameInput.isNotBlank() && workspaceNameInput.trim() != workspace.name,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StudioInk),
                            modifier = Modifier.testTag("save_workspace_name_button")
                        ) {
                            Text("Rename", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { showDeleteWsDialog = true },
                            enabled = isOwner && canDeleteWorkspace,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isOwner && canDeleteWorkspace) RedSolid.copy(alpha = 0.6f) else StudioBorder),
                            modifier = Modifier.testTag("delete_workspace_button")
                        ) {
                            Icon(
                                Icons.Filled.DeleteOutline,
                                contentDescription = null,
                                tint = if (isOwner && canDeleteWorkspace) RedText else StudioInkSubtle,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "Delete Workspace",
                                fontSize = 12.sp,
                                color = if (isOwner && canDeleteWorkspace) RedText else StudioInkSubtle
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
                            modifier = Modifier.testTag("settings_test_reminder_button")
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(14.dp), tint = StudioInk)
                            Spacer(Modifier.width(4.dp))
                            Text("Test Reminder", fontSize = 12.sp, color = StudioInk)
                        }
                    }
                    if (!canDeleteWorkspace) {
                        Text(
                            "At least one workspace must remain.",
                            fontSize = 10.sp,
                            color = StudioInkSubtle
                        )
                    }
                }
            }
        }

        // 1. Custom Account Publish Presets
        item {
            StudioCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Custom Account Publish Presets", style = MaterialTheme.typography.titleSmall)
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StudioSurfaceAlt,
                        border = BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = presetName,
                                onValueChange = { presetName = it },
                                label = { Text("Preset Name") },
                                placeholder = { Text("e.g. All IG & FB") },
                                enabled = !isReadOnly,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = presetTags,
                                onValueChange = { presetTags = it },
                                label = { Text("Default Hashtags") },
                                placeholder = { Text("#brand #daily") },
                                enabled = !isReadOnly,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                workspace.accounts.forEach { acc ->
                                    val sel = acc.id in presetAccIds
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (sel) StudioInk else StudioSurface,
                                        border = BorderStroke(1.dp, if (sel) StudioInk else StudioBorderStrong),
                                        modifier = Modifier.clickable(enabled = !isReadOnly) {
                                            presetAccIds = if (sel) presetAccIds - acc.id else presetAccIds + acc.id
                                        }
                                    ) {
                                        Text(
                                            text = "${acc.platformType.shortCode}: ${acc.displayName}",
                                            fontSize = 11.sp,
                                            color = if (sel) Color.White else StudioInkMuted,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    onSavePreset(presetName, presetAccIds.toList(), presetTags)
                                    presetName = ""
                                    presetAccIds = emptySet()
                                    presetTags = ""
                                },
                                enabled = !isReadOnly && presetName.isNotBlank() && presetAccIds.isNotEmpty(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioInk)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save Preset", fontSize = 12.sp)
                            }
                        }
                    }

                    workspace.presets.forEach { p ->
                        HorizontalDivider(color = StudioBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    text = p.accountIds.joinToString(", ") { accountMap[it]?.displayName ?: it } +
                                        if (p.defaultHashtags.isNotEmpty()) " • ${p.defaultHashtags.joinToString(" ")}" else "",
                                    fontSize = 11.sp,
                                    color = StudioInkSubtle
                                )
                            }
                            IconButton(onClick = { onDeletePreset(p.id) }, enabled = !isReadOnly) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${p.name}", tint = StudioInkSubtle, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // 2. Team Members & RBAC
        item {
            StudioCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.People, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Team Members & RBAC Access", style = MaterialTheme.typography.titleSmall)
                    }

                    if (isOwner) {
                        OutlinedTextField(
                            value = inviteEmail,
                            onValueChange = { inviteEmail = it },
                            label = { Text("Teammate Email") },
                            placeholder = { Text("teammate@example.com") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            ExposedDropdownMenuBox(
                                expanded = inviteRoleExpanded,
                                onExpandedChange = { inviteRoleExpanded = !inviteRoleExpanded },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = inviteRole.replaceFirstChar { it.uppercase() },
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Role") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(inviteRoleExpanded) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().menuAnchor()
                                )
                                ExposedDropdownMenu(
                                    expanded = inviteRoleExpanded,
                                    onDismissRequest = { inviteRoleExpanded = false },
                                    modifier = Modifier.background(StudioSurface)
                                ) {
                                    listOf("editor", "viewer").forEach { r ->
                                        DropdownMenuItem(
                                            text = { Text(r.replaceFirstChar { it.uppercase() }) },
                                            onClick = { inviteRole = r; inviteRoleExpanded = false }
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    onInviteMember(inviteEmail, inviteRole)
                                    inviteEmail = ""
                                },
                                enabled = inviteEmail.isNotBlank(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioInk)
                            ) {
                                Text("Invite", fontSize = 12.sp)
                            }
                        }
                    }

                    workspace.members.forEach { m ->
                        HorizontalDivider(color = StudioBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(m.displayName, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(m.email, fontSize = 11.sp, color = StudioInkSubtle)
                            }
                            Surface(shape = RoundedCornerShape(999.dp), color = StudioSurfaceAlt) {
                                Text(
                                    m.role.replaceFirstChar { it.uppercase() },
                                    fontSize = 11.sp,
                                    color = StudioInkMuted,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (workspace.pendingInvites.isNotEmpty()) {
                        HorizontalDivider(color = StudioBorder)
                        Text("PENDING INVITES", style = MaterialTheme.typography.labelSmall)
                        workspace.pendingInvites.forEach { inv ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${inv.email} (${inv.role})", fontSize = 12.sp, color = StudioInkMuted)
                                if (isOwner) {
                                    TextButton(onClick = { onCancelInvite(inv.email) }) {
                                        Text("Cancel", fontSize = 11.sp, color = RedSolid)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Portable JSON Backup & Restore
        item {
            StudioCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = EmeraldSolid, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Portable JSON Backup & Restore", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        "OAuth tokens are excluded. Restore enforces schema v1.0 validation, sanitizes IDs, and demotes expired scheduled posts to drafts.",
                        fontSize = 11.sp,
                        color = StudioInkSubtle,
                        lineHeight = 16.sp
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val slug = workspace.name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-")
                                val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                exportLauncher.launch("crosspost-$slug-backup-$date.json")
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StudioInk)
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save JSON", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val json = StudioUtils.buildBackupJson(workspace)
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("CrossPost Backup", json))
                                onShowMessage(true, "Workspace JSON backup copied to clipboard.")
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp), tint = StudioInk)
                            Spacer(Modifier.width(4.dp))
                            Text("Copy JSON", fontSize = 12.sp, color = StudioInk)
                        }
                        if (isOwner) {
                            OutlinedButton(
                                onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(14.dp), tint = StudioInk)
                                Spacer(Modifier.width(4.dp))
                                Text("Restore File", fontSize = 12.sp, color = StudioInk)
                            }
                        }
                    }

                    parsedBackup?.let { backup ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AmberBg,
                            border = BorderStroke(1.dp, AmberBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Warning, contentDescription = null, tint = AmberText, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Ready: ${backup.posts.size} posts, ${backup.presets.size} presets",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AmberText
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { convertPastToDraft = !convertPastToDraft }
                                ) {
                                    Checkbox(checked = convertPastToDraft, onCheckedChange = { convertPastToDraft = it })
                                    Text("Convert past-dated schedules to Drafts", fontSize = 12.sp, color = AmberText)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            onRestoreBackup(backup, convertPastToDraft)
                                            parsedBackup = null
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = StudioInk)
                                    ) {
                                        Text("Confirm Restore", fontSize = 12.sp)
                                    }
                                    OutlinedButton(onClick = { parsedBackup = null }, shape = RoundedCornerShape(8.dp)) {
                                        Text("Cancel", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Optional Cloud Run Backend URL
        item {
            StudioCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Dns, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cloud Run Backend API URL", style = MaterialTheme.typography.titleSmall)
                    }
                    OutlinedTextField(
                        value = backendUrl,
                        onValueChange = { backendUrl = it },
                        label = { Text("Optional Live Bridge URL") },
                        placeholder = { Text("https://crosspost-studio-api-xxxx.a.run.app") },
                        enabled = isOwner,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSaveAndTestBackendUrl(backendUrl) },
                        enabled = isOwner && !isTestingBridge,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StudioInk)
                    ) {
                        if (isTestingBridge) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(if (isTestingBridge) "Testing..." else "Save & Test /health", fontSize = 12.sp)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }

    if (showDeleteWsDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteWsDialog = false },
            containerColor = StudioSurface,
            title = { Text("Delete \"${workspace.name}\"?", style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    "All posts, accounts, templates, and presets inside this isolated workspace will be permanently removed from this device.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteWsDialog = false
                        onDeleteWorkspace()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedSolid)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteWsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showQrSyncDialog) {
        WorkspaceQrSyncDialog(
            workspace = workspace,
            onImportSyncCode = onImportQrWorkspace,
            onShowMessage = onShowMessage,
            onDismiss = { showQrSyncDialog = false }
        )
    }
}
