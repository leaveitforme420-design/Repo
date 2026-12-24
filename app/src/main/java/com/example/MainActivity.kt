package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppTab
import com.example.ui.StudioViewModel
import com.example.ui.components.CreateWorkspaceDialog
import com.example.ui.components.StatusBanner
import com.example.ui.components.StudioBottomBar
import com.example.ui.components.StudioSidebarContent
import com.example.ui.components.SwitchProfileDialog
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.ConnectedAccountsScreen
import com.example.ui.screens.PublisherScreen
import com.example.ui.screens.RepurposeAiScreen
import com.example.ui.screens.SchedulerScreen
import com.example.ui.screens.SettingsBackupScreen
import com.example.ui.theme.CrossPostStudioTheme
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceAlt
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: StudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)
        setContent {
            CrossPostStudioTheme {
                CrossPostStudioApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    @Suppress("DEPRECATION")
    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val type = intent.type.orEmpty()
                if (type.startsWith("text/")) {
                    intent.getStringExtra(Intent.EXTRA_TEXT)?.let { viewModel.handleIncomingShareText(it) }
                } else if (type.startsWith("image/") || type.startsWith("video/")) {
                    val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                    } else {
                        intent.getParcelableExtra(Intent.EXTRA_STREAM)
                    }
                    uri?.let { viewModel.handleIncomingShareMedia(listOf(it)) }
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val type = intent.type.orEmpty()
                if (type.startsWith("image/") || type.startsWith("video/")) {
                    val uris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                    } else {
                        intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                    }
                    if (!uris.isNullOrEmpty()) viewModel.handleIncomingShareMedia(uris)
                }
            }
        }
    }
}

@Composable
private fun CrossPostStudioApp(
    viewModel: StudioViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val shareAppLink: () -> Unit = {
        val url = context.getString(R.string.shared_app_url)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "CrossPost Studio")
            putExtra(Intent.EXTRA_TEXT, "Open CrossPost Studio on any device or browser: $url")
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share CrossPost Studio"))
    }

    var showCreateWsDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }

    // Return to Accounts tab on system back from secondary tabs
    BackHandler(enabled = state.activeTab != AppTab.ACCOUNTS) {
        viewModel.selectTab(AppTab.ACCOUNTS)
    }

    val sidebarContent: @Composable (onClose: (() -> Unit)?) -> Unit = { onClose ->
        StudioSidebarContent(
            workspaces = state.workspaces,
            activeWorkspace = state.activeWorkspace,
            activeTab = state.activeTab,
            role = state.role,
            user = state.user,
            onSelectWorkspace = {
                viewModel.switchWorkspace(it)
                onClose?.invoke()
            },
            onCreateWorkspaceClick = { showCreateWsDialog = true },
            onSelectTab = { viewModel.selectTab(it) },
            onOpenProfileClick = { showProfileDialog = true },
            onShareAppClick = {
                onClose?.invoke()
                shareAppLink()
            },
            onCloseDrawer = onClose
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(StudioBg)) {
        val isWideScreen = maxWidth >= 840.dp

        val mainContent: @Composable () -> Unit = {
            val activeWs = state.activeWorkspace
            Column(modifier = Modifier.fillMaxSize().background(StudioBg)) {
                // Compact Top Bar (shown only on phone/narrow screens)
                if (!isWideScreen) {
                    Surface(
                        color = StudioSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(width = 1.dp, color = StudioBorder)
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("open_drawer_button")
                                ) {
                                    Icon(Icons.Filled.Menu, contentDescription = "Open menu", tint = StudioInk)
                                }
                                Text(
                                    text = "CrossPost Studio",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = StudioSurfaceAlt,
                                    border = BorderStroke(1.dp, StudioBorder),
                                    modifier = Modifier.clickable { viewModel.selectTab(AppTab.SETTINGS) }
                                ) {
                                    Text(
                                        text = state.role.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = StudioInkMuted,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.selectTab(AppTab.SETTINGS) },
                                    modifier = Modifier.testTag("topbar_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Settings,
                                        contentDescription = "Presets & Backup",
                                        tint = if (state.activeTab == AppTab.SETTINGS) StudioInk else StudioInkMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.statusBarsPadding())
                }

                // Inline Status Banner
                AnimatedVisibility(visible = state.banner != null) {
                    state.banner?.let { banner ->
                        StatusBanner(
                            banner = banner,
                            onDismiss = { viewModel.dismissBanner() },
                            onAction = if (banner.actionLabel != null) {
                                { viewModel.performUndo() }
                            } else null,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }

                // Main Content Area
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (state.isLoading || activeWs == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = StudioInk)
                        }
                    } else {
                        when (state.activeTab) {
                            AppTab.ACCOUNTS -> ConnectedAccountsScreen(
                                workspace = activeWs,
                                isReadOnly = state.isReadOnly,
                                onConnectAccount = viewModel::connectAccount,
                                onDisconnectAccount = viewModel::disconnectAccount,
                                onReadOnlyWarning = {
                                    viewModel.showBanner(false, "Viewers have read-only access. Switch role in Presets & Backup.")
                                }
                            )
                            AppTab.COMPOSE -> PublisherScreen(
                                workspace = activeWs,
                                isReadOnly = state.isReadOnly,
                                isPublishing = state.isPublishing,
                                isProcessingMedia = state.isProcessingMedia,
                                lastPublishedPost = state.lastPublishedPost,
                                draftHandoff = state.draftHandoff,
                                onDraftConsumed = viewModel::consumeDraftHandoff,
                                onProcessMedia = viewModel::processSelectedMedia,
                                onTransformMedia = viewModel::transformMediaAspect,
                                onApplyWatermark = viewModel::applyImageWatermark,
                                onAutoSaveDraft = viewModel::autoSaveComposerDraft,
                                onClearAutoDraft = viewModel::clearComposerDraft,
                                onPublishNow = viewModel::publishNow,
                                onSaveDraft = viewModel::saveDraft,
                                onUpdatePost = viewModel::updateExistingPost,
                                onSchedule = viewModel::schedulePost,
                                onRetryFailed = viewModel::retryFailedAccounts,
                                onEditPost = viewModel::editPostInComposer,
                                onDuplicatePost = viewModel::duplicatePostToComposer,
                                onSaveTemplate = viewModel::saveCaptionTemplate,
                                onDeleteTemplate = viewModel::deleteCaptionTemplate,
                                onSavePack = viewModel::saveHashtagPack,
                                onDeletePack = viewModel::deleteHashtagPack,
                                onShowMessage = viewModel::showBanner
                            )
                            AppTab.REPURPOSE -> RepurposeAiScreen(
                                workspace = activeWs,
                                isReadOnly = state.isReadOnly,
                                isAnalyzing = state.isAnalyzingAi,
                                aiResult = state.aiResult,
                                sharedUrl = state.sharedUrlHandoff,
                                onSharedUrlConsumed = viewModel::consumeSharedUrl,
                                onAnalyzeUrl = viewModel::analyzeUrlWithAi,
                                onRepurposeSource = viewModel::repurposeSourcePost,
                                onAddSource = viewModel::addSourceAccount,
                                onRemoveSource = viewModel::removeSourceAccount,
                                onSendToPublisher = viewModel::sendDraftToPublisher,
                                onMetaQuickAction = viewModel::metaQuickPublish,
                                onSavePromptPreset = viewModel::savePromptPreset,
                                onDeletePromptPreset = viewModel::deletePromptPreset,
                                onLoadHistory = viewModel::loadRewriteFromHistory,
                                onDeleteHistory = viewModel::deleteRewriteHistoryEntry,
                                onSaveAsTemplate = viewModel::saveCaptionTemplate
                            )
                            AppTab.QUEUE -> SchedulerScreen(
                                workspace = activeWs,
                                isReadOnly = state.isReadOnly,
                                onSaveConfig = viewModel::saveScheduleConfig,
                                onPostAction = viewModel::postAction,
                                onEditPost = viewModel::editPostInComposer,
                                onDuplicatePost = viewModel::duplicatePostToComposer,
                                onTestReminder = viewModel::sendTestReminderNotification
                            )
                            AppTab.ANALYTICS -> AnalyticsScreen(
                                workspace = activeWs,
                                isReadOnly = state.isReadOnly,
                                isSyncing = state.isSyncingInsights,
                                onSyncInsights = viewModel::syncInsights,
                                onShowMessage = viewModel::showBanner
                            )
                            AppTab.SETTINGS -> SettingsBackupScreen(
                                workspace = activeWs,
                                role = state.role,
                                canDeleteWorkspace = state.workspaces.size > 1,
                                isTestingBridge = state.isTestingBridge,
                                onChangeRole = viewModel::setRole,
                                onRenameWorkspace = viewModel::renameActiveWorkspace,
                                onDeleteWorkspace = viewModel::deleteActiveWorkspace,
                                onSavePreset = viewModel::savePreset,
                                onDeletePreset = viewModel::deletePreset,
                                onInviteMember = viewModel::inviteMember,
                                onCancelInvite = viewModel::cancelInvite,
                                onRestoreBackup = viewModel::applyRestoredBackup,
                                onSaveAndTestBackendUrl = viewModel::saveAndTestBackendUrl,
                                onTestReminder = viewModel::sendTestReminderNotification,
                                onShowMessage = viewModel::showBanner,
                                onImportQrWorkspace = viewModel::importWorkspaceFromQrCode
                            )
                        }
                    }
                }
            }
        }

        if (isWideScreen) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.border(width = 1.dp, color = StudioBorder)) {
                    sidebarContent(null)
                }
                Box(modifier = Modifier.weight(1f)) {
                    mainContent()
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = StudioSurface,
                        drawerContentColor = StudioInk,
                        windowInsets = WindowInsets(0, 0, 0, 0)
                    ) {
                        sidebarContent { scope.launch { drawerState.close() } }
                    }
                }
            ) {
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    containerColor = StudioBg,
                    bottomBar = {
                        StudioBottomBar(
                            activeTab = state.activeTab,
                            onSelectTab = viewModel::selectTab
                        )
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        mainContent()
                    }
                }
            }
        }
    }

    if (showCreateWsDialog) {
        CreateWorkspaceDialog(
            onDismiss = { showCreateWsDialog = false },
            onCreate = {
                viewModel.createWorkspace(it)
                showCreateWsDialog = false
            }
        )
    }

    if (showProfileDialog) {
        SwitchProfileDialog(
            currentUser = state.user,
            onDismiss = { showProfileDialog = false },
            onSave = { name, email ->
                viewModel.updateUserProfile(name, email)
                showProfileDialog = false
            }
        )
    }
}
