package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.WorkspaceQrSync
import com.example.model.Workspace
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldText
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderStrong
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioInkSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceAlt
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkspaceQrSyncDialog(
    workspace: Workspace,
    onImportSyncCode: (String) -> Unit,
    onShowMessage: (Boolean, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf("share") }
    var importCode by remember { mutableStateOf("") }
    var isDecodingImage by remember { mutableStateOf(false) }

    val encoded = remember(workspace) { WorkspaceQrSync.encodeWorkspace(workspace) }
    val qrBitmap = remember(encoded.code) { WorkspaceQrSync.generateQrBitmap(encoded.code, 720) }

    val qrPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isDecodingImage = true
                WorkspaceQrSync.decodeQrFromUri(context, uri)
                    .onSuccess { decoded ->
                        importCode = decoded
                        onImportSyncCode(decoded)
                        onDismiss()
                    }
                    .onFailure { err ->
                        onShowMessage(false, "Could not read QR code: ${err.message}")
                    }
                isDecodingImage = false
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(20.dp), tint = StudioInk)
                        Spacer(Modifier.width(6.dp))
                        Text("Workspace QR Sync", style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                    }
                }

                // Mode Switch
                Surface(shape = RoundedCornerShape(10.dp), color = StudioSurfaceAlt) {
                    Row(modifier = Modifier.padding(4.dp).fillMaxWidth()) {
                        listOf(
                            "share" to "Show QR",
                            "import" to "Load From QR"
                        ).forEach { (id, lbl) ->
                            val active = mode == id
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = if (active) StudioSurface else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { mode = id }
                                    .testTag("qr_mode_$id")
                            ) {
                                Text(
                                    text = lbl,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) StudioInk else StudioInkMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp).fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                if (mode == "share") {
                    Text(
                        text = "Scan this QR code or share the sync code to clone \"${workspace.name}\" (accounts, drafts, scheduled posts & templates) to a nearby device.",
                        fontSize = 11.sp,
                        color = StudioInkSubtle,
                        lineHeight = 16.sp
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Workspace QR sync code for ${workspace.name}",
                                modifier = Modifier.size(220.dp)
                            )
                        } else {
                            Text("Could not generate QR bitmap", fontSize = 12.sp, color = StudioInkSubtle)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldBg,
                        border = BorderStroke(1.dp, EmeraldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${workspace.accounts.size} accounts • ${encoded.includedPosts} posts/drafts • ${encoded.compressedBytes} B compressed",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = EmeraldText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp).fillMaxWidth()
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("CrossPost QR Sync Code", encoded.code))
                                onShowMessage(true, "Workspace sync code copied.")
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StudioInk),
                            modifier = Modifier.testTag("copy_qr_code_button")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy Code", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "CrossPost Studio Sync: ${workspace.name}")
                                    putExtra(Intent.EXTRA_TEXT, encoded.code)
                                }
                                context.startActivity(Intent.createChooser(share, "Share Workspace Sync Code"))
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, StudioBorderStrong),
                            modifier = Modifier.testTag("share_qr_code_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(14.dp), tint = StudioInk)
                            Spacer(Modifier.width(4.dp))
                            Text("Share Code", fontSize = 12.sp, color = StudioInk)
                        }
                    }
                } else {
                    Text(
                        text = "Pick a QR screenshot from Photos or paste a sync code starting with \"${WorkspaceQrSync.PREFIX}\" to load it as a new isolated workspace.",
                        fontSize = 11.sp,
                        color = StudioInkSubtle,
                        lineHeight = 16.sp
                    )

                    OutlinedButton(
                        onClick = {
                            qrPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !isDecodingImage,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, StudioBorderStrong),
                        modifier = Modifier.fillMaxWidth().testTag("scan_qr_image_button")
                    ) {
                        if (isDecodingImage) {
                            CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp), tint = StudioInk)
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(if (isDecodingImage) "Scanning QR..." else "Scan QR Image / Screenshot", fontSize = 12.sp, color = StudioInk)
                    }

                    OutlinedTextField(
                        value = importCode,
                        onValueChange = { importCode = it },
                        label = { Text("Paste Sync Code") },
                        placeholder = { Text("cpsqr1:...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth().testTag("paste_qr_code_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                if (clip.isNotBlank()) importCode = clip
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Paste", fontSize = 12.sp, color = StudioInk)
                        }
                        Button(
                            onClick = {
                                onImportSyncCode(importCode)
                                onDismiss()
                            },
                            enabled = importCode.contains(WorkspaceQrSync.PREFIX),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StudioInk),
                            modifier = Modifier.weight(1f).testTag("import_qr_workspace_button")
                        ) {
                            Text("Load Workspace", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
