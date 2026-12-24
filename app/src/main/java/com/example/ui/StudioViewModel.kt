package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.MediaPreFlight
import com.example.data.PlaceholderAiRepository
import com.example.data.PostReminderScheduler
import com.example.data.StudioDatabase
import com.example.data.StudioRepository
import com.example.data.StudioUtils
import com.example.data.WorkspaceQrSync
import com.example.model.AccountPublishResult
import com.example.model.AiRewriteResult
import com.example.model.AppTab
import com.example.model.BannerMessage
import com.example.model.CachedSourcePost
import com.example.model.CaptionTemplate
import com.example.model.CaptionVariant
import com.example.model.ComposerDraft
import com.example.model.DraftHandoff
import com.example.model.HashtagGroups
import com.example.model.HashtagPack
import com.example.model.MediaItem
import com.example.model.PendingInvite
import com.example.model.PlatformOverrides
import com.example.model.PlatformReadyCopy
import com.example.model.PlatformType
import com.example.model.PostInsights
import com.example.model.PostRecord
import com.example.model.PromptPreset
import com.example.model.PublishPreset
import com.example.model.RewriteHistoryEntry
import com.example.model.ScheduleConfig
import com.example.model.SocialAccount
import com.example.model.SourceAccount
import com.example.model.StarterData
import com.example.model.StudioUser
import com.example.model.Workspace
import com.example.model.WorkspaceMember
import com.example.model.WorkspaceRole
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

data class StudioUiState(
    val isLoading: Boolean = true,
    val workspaces: List<Workspace> = emptyList(),
    val activeWorkspaceId: String = "",
    val activeTab: AppTab = AppTab.ACCOUNTS,
    val role: WorkspaceRole = WorkspaceRole.OWNER,
    val user: StudioUser = StudioUser(
        name = "Studio Owner",
        email = "owner@mainbrand.in",
        mode = "Offline-First Room Storage"
    ),
    val banner: BannerMessage? = null,
    val draftHandoff: DraftHandoff? = null,
    val sharedUrlHandoff: String? = null,
    val isProcessingMedia: Boolean = false,
    val isPublishing: Boolean = false,
    val isAnalyzingAi: Boolean = false,
    val isSyncingInsights: Boolean = false,
    val lastInsightsSyncMs: Long = 0L,
    val isTestingBridge: Boolean = false,
    val lastPublishedPost: PostRecord? = null,
    val aiResult: AiRewriteResult? = null,
    val aiSourceUrl: String = ""
) {
    val activeWorkspace: Workspace?
        get() = workspaces.firstOrNull { it.id == activeWorkspaceId } ?: workspaces.firstOrNull()

    val isReadOnly: Boolean get() = role == WorkspaceRole.VIEWER
    val isOwner: Boolean get() = role == WorkspaceRole.OWNER
}

class StudioViewModel @JvmOverloads constructor(
    application: Application,
    private val aiRepository: AiRepository = PlaceholderAiRepository()
) : AndroidViewModel(application) {

    private val repository = StudioRepository(StudioDatabase.getInstance(application).workspaceDao())
    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()
    private var pendingUndoAction: (() -> Unit)? = null

    init {
        PostReminderScheduler.ensureChannel(application)
        viewModelScope.launch {
            repository.seedIfEmpty()
            repository.workspacesFlow.collect { list ->
                _uiState.update { state ->
                    val nextActiveId = when {
                        state.activeWorkspaceId.isNotBlank() && list.any { it.id == state.activeWorkspaceId } -> state.activeWorkspaceId
                        else -> list.firstOrNull()?.id.orEmpty()
                    }
                    state.copy(
                        isLoading = false,
                        workspaces = list,
                        activeWorkspaceId = nextActiveId
                    )
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun switchWorkspace(workspaceId: String) {
        val target = _uiState.value.workspaces.firstOrNull { it.id == workspaceId } ?: return
        _uiState.update {
            it.copy(
                activeWorkspaceId = workspaceId,
                draftHandoff = null,
                lastPublishedPost = null,
                aiResult = null,
                banner = BannerMessage(true, "Switched to \"${target.name}\" (isolated state reset).")
            )
        }
    }

    fun createWorkspace(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val user = _uiState.value.user
        val created = Workspace(
            id = "ws_${System.currentTimeMillis()}",
            name = clean,
            timezone = "Asia/Kolkata",
            defaultLanguage = "English",
            defaultTone = "Viral & Engaging",
            scheduleConfig = ScheduleConfig(),
            members = listOf(WorkspaceMember("user_owner", user.name, user.email, "owner")),
            dailyTrend = StarterData.generate14DaySeries(1200.0, 800.0)
        )
        viewModelScope.launch {
            repository.saveWorkspace(created)
            _uiState.update {
                it.copy(
                    activeWorkspaceId = created.id,
                    draftHandoff = null,
                    lastPublishedPost = null,
                    aiResult = null,
                    banner = BannerMessage(true, "Created isolated workspace \"${created.name}\".")
                )
            }
        }
    }

    fun setRole(role: WorkspaceRole) {
        _uiState.update {
            it.copy(
                role = role,
                banner = BannerMessage(true, "Active workspace role switched to ${role.label.uppercase()}.")
            )
        }
    }

    fun updateUserProfile(name: String, email: String) {
        val cleanEmail = email.trim().ifBlank { "guest@crosspost.studio" }
        val cleanName = name.trim().ifBlank { cleanEmail.substringBefore('@') }
        _uiState.update {
            it.copy(
                user = StudioUser(cleanName, cleanEmail, "Offline-First Room Storage"),
                banner = BannerMessage(true, "Active profile updated to $cleanEmail.")
            )
        }
    }

    fun renameActiveWorkspace(newName: String) {
        val clean = newName.trim()
        val ws = _uiState.value.activeWorkspace ?: return
        if (!_uiState.value.isOwner || clean.isEmpty()) return
        if (clean == ws.name) return
        val updated = ws.copy(name = clean.take(60))
        viewModelScope.launch {
            repository.saveWorkspace(updated)
            showBanner(true, "Renamed workspace to \"${updated.name}\".")
        }
    }

    fun deleteActiveWorkspace() {
        val state = _uiState.value
        if (!state.isOwner) return
        val target = state.activeWorkspace ?: return
        if (state.workspaces.size <= 1) {
            showBanner(false, "Cannot delete the last remaining workspace.")
            return
        }
        val fallback = state.workspaces.firstOrNull { it.id != target.id } ?: return
        viewModelScope.launch {
            target.posts.filter { it.status == "scheduled" }.forEach {
                PostReminderScheduler.cancelReminder(getApplication(), it.id)
            }
            repository.deleteWorkspace(target.id)
            _uiState.update {
                it.copy(
                    activeWorkspaceId = fallback.id,
                    draftHandoff = null,
                    lastPublishedPost = null,
                    aiResult = null,
                    banner = BannerMessage(true, "Deleted workspace \"${target.name}\".")
                )
            }
        }
    }

    fun showBanner(isSuccess: Boolean, text: String) {
        pendingUndoAction = null
        _uiState.update { it.copy(banner = BannerMessage(isSuccess, text)) }
    }

    private fun showUndoBanner(text: String, onUndo: () -> Unit) {
        pendingUndoAction = onUndo
        _uiState.update { it.copy(banner = BannerMessage(true, text, actionLabel = "Undo")) }
    }

    fun performUndo() {
        val action = pendingUndoAction ?: return
        pendingUndoAction = null
        action()
    }

    fun dismissBanner() {
        pendingUndoAction = null
        _uiState.update { it.copy(banner = null) }
    }

    fun sendDraftToPublisher(draft: DraftHandoff) {
        _uiState.update {
            it.copy(
                draftHandoff = draft,
                activeTab = AppTab.COMPOSE,
                banner = BannerMessage(true, "Prepared post loaded into 1-Click Publisher.")
            )
        }
    }

    fun consumeDraftHandoff() {
        _uiState.update { it.copy(draftHandoff = null) }
    }

    fun consumeSharedUrl() {
        _uiState.update { it.copy(sharedUrlHandoff = null) }
    }

    fun handleIncomingShareText(sharedText: String) {
        val clean = sharedText.trim()
        if (clean.isEmpty()) return
        if (WorkspaceQrSync.isSyncCode(clean)) {
            importWorkspaceFromQrCode(clean)
            return
        }
        val urlRegex = Regex("https?://\\S+")
        val matchedUrl = urlRegex.find(clean)?.value
        if (matchedUrl != null) {
            _uiState.update {
                it.copy(
                    sharedUrlHandoff = matchedUrl,
                    activeTab = AppTab.REPURPOSE,
                    banner = BannerMessage(true, "Shared URL loaded into URL & Source AI.")
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    draftHandoff = DraftHandoff(caption = clean, hashtags = emptyList()),
                    activeTab = AppTab.COMPOSE,
                    banner = BannerMessage(true, "Shared text loaded into 1-Click Publisher.")
                )
            }
        }
    }

    fun importWorkspaceFromQrCode(rawCode: String) {
        WorkspaceQrSync.parseSyncCode(rawCode)
            .onSuccess { syncedWs ->
                viewModelScope.launch {
                    repository.saveWorkspace(syncedWs)
                    _uiState.update {
                        it.copy(
                            activeWorkspaceId = syncedWs.id,
                            draftHandoff = null,
                            lastPublishedPost = null,
                            aiResult = null,
                            banner = BannerMessage(
                                true,
                                "Loaded \"${syncedWs.name}\" (${syncedWs.accounts.size} accounts, ${syncedWs.posts.size} posts/drafts)."
                            )
                        )
                    }
                }
            }
            .onFailure { err ->
                showBanner(false, "QR sync failed: ${err.message}")
            }
    }

    fun handleIncomingShareMedia(uris: List<Uri>) {
        if (uris.isEmpty()) return
        selectTab(AppTab.COMPOSE)
        processSelectedMedia(uris) { items ->
            _uiState.update {
                it.copy(
                    draftHandoff = DraftHandoff(
                        caption = "",
                        hashtags = emptyList(),
                        media = items
                    ),
                    activeTab = AppTab.COMPOSE
                )
            }
        }
    }

    fun editPostInComposer(post: PostRecord) {
        if (_uiState.value.isReadOnly) {
            showBanner(false, "Viewers have read-only access.")
            return
        }
        val label = when (post.status) {
            "scheduled" -> "Editing Scheduled Post"
            "draft" -> "Editing Draft"
            else -> "Editing Post"
        }
        _uiState.update {
            it.copy(
                draftHandoff = DraftHandoff(
                    caption = post.caption,
                    hashtags = post.hashtags,
                    media = post.media,
                    overrides = post.platformOverrides,
                    targetAccountIds = post.targetAccountIds,
                    editingPostId = post.id,
                    editingStatusLabel = label,
                    editingScheduledForIso = post.scheduledForIso
                ),
                activeTab = AppTab.COMPOSE,
                banner = BannerMessage(true, "$label — save changes when ready.")
            )
        }
    }

    fun duplicatePostToComposer(post: PostRecord) {
        if (_uiState.value.isReadOnly) {
            showBanner(false, "Viewers have read-only access.")
            return
        }
        _uiState.update {
            it.copy(
                draftHandoff = DraftHandoff(
                    caption = post.caption,
                    hashtags = post.hashtags,
                    media = post.media,
                    overrides = post.platformOverrides,
                    targetAccountIds = post.targetAccountIds,
                    editingPostId = null
                ),
                activeTab = AppTab.COMPOSE,
                banner = BannerMessage(true, "Duplicated post into Composer as a new draft.")
            )
        }
    }

    fun updateExistingPost(
        postId: String,
        caption: String,
        hashtags: List<String>,
        media: List<MediaItem>,
        targetIds: List<String>,
        overrides: PlatformOverrides,
        scheduledForIso: String?
    ) {
        if (_uiState.value.isReadOnly) return
        val existing = _uiState.value.activeWorkspace?.posts?.firstOrNull { it.id == postId }
        val finalIso = scheduledForIso ?: existing?.scheduledForIso
        updateActiveWorkspace { ws ->
            ws.copy(
                posts = ws.posts.map { p ->
                    if (p.id == postId) {
                        p.copy(
                            caption = caption,
                            hashtags = hashtags,
                            media = media,
                            targetAccountIds = targetIds,
                            platformOverrides = overrides,
                            scheduledForIso = finalIso
                        )
                    } else p
                }
            )
        }
        if (existing?.status == "scheduled" && finalIso != null) {
            StudioUtils.parseIsoMillis(finalIso)?.let { triggerMs ->
                PostReminderScheduler.scheduleReminder(getApplication(), postId, caption, triggerMs)
            }
        }
        showBanner(true, "Saved changes to existing post.")
    }

    fun saveCaptionTemplate(title: String, body: String, rawTags: String) {
        if (_uiState.value.isReadOnly || title.isBlank() || body.isBlank()) return
        val tags = rawTags.split(Regex("[\\s,]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { if (it.startsWith("#")) it else "#$it" }
        val template = CaptionTemplate(
            id = "tpl_${System.currentTimeMillis()}",
            title = title.trim().take(60),
            body = body.trim(),
            defaultHashtags = tags
        )
        updateActiveWorkspace { it.copy(captionTemplates = listOf(template) + it.captionTemplates) }
        showBanner(true, "Saved caption template \"${template.title}\".")
    }

    fun deleteCaptionTemplate(templateId: String) {
        if (_uiState.value.isReadOnly) return
        val ws = _uiState.value.activeWorkspace ?: return
        val removed = ws.captionTemplates.firstOrNull { it.id == templateId } ?: return
        val removedIdx = ws.captionTemplates.indexOf(removed).coerceAtLeast(0)
        updateActiveWorkspace { it.copy(captionTemplates = it.captionTemplates.filterNot { t -> t.id == templateId }) }
        showUndoBanner("Deleted template \"${removed.title}\".") {
            updateActiveWorkspace { current ->
                if (current.captionTemplates.any { it.id == removed.id }) current
                else {
                    val mutable = current.captionTemplates.toMutableList()
                    mutable.add(removedIdx.coerceAtMost(mutable.size), removed)
                    current.copy(captionTemplates = mutable)
                }
            }
            showBanner(true, "Restored template \"${removed.title}\".")
        }
    }

    fun saveHashtagPack(name: String, rawTags: String) {
        if (_uiState.value.isReadOnly || name.isBlank() || rawTags.isBlank()) return
        val tags = rawTags.split(Regex("[\\s,]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { if (it.startsWith("#")) it else "#$it" }
            .distinct()
        val pack = HashtagPack(
            id = "pack_${System.currentTimeMillis()}",
            name = name.trim().take(40),
            hashtags = tags
        )
        updateActiveWorkspace { it.copy(hashtagPacks = listOf(pack) + it.hashtagPacks) }
        showBanner(true, "Saved hashtag pack \"${pack.name}\".")
    }

    fun deleteHashtagPack(packId: String) {
        if (_uiState.value.isReadOnly) return
        val ws = _uiState.value.activeWorkspace ?: return
        val removed = ws.hashtagPacks.firstOrNull { it.id == packId } ?: return
        val removedIdx = ws.hashtagPacks.indexOf(removed).coerceAtLeast(0)
        updateActiveWorkspace { it.copy(hashtagPacks = it.hashtagPacks.filterNot { p -> p.id == packId }) }
        showUndoBanner("Deleted pack \"${removed.name}\".") {
            updateActiveWorkspace { current ->
                if (current.hashtagPacks.any { it.id == removed.id }) current
                else {
                    val mutable = current.hashtagPacks.toMutableList()
                    mutable.add(removedIdx.coerceAtMost(mutable.size), removed)
                    current.copy(hashtagPacks = mutable)
                }
            }
            showBanner(true, "Restored hashtag pack \"${removed.name}\".")
        }
    }

    private fun updateActiveWorkspace(transform: (Workspace) -> Workspace) {
        val ws = _uiState.value.activeWorkspace ?: return
        val updated = transform(ws)
        viewModelScope.launch {
            repository.saveWorkspace(updated)
        }
    }

    // ---- Connected Accounts ----
    fun connectAccount(platform: PlatformType, displayName: String, handleOrUrl: String, followers: Long) {
        if (_uiState.value.isReadOnly) {
            showBanner(false, "Viewers have read-only access. Switch role in Settings.")
            return
        }
        val cleanName = displayName.trim()
        val cleanHandle = handleOrUrl.trim()
        if (cleanName.isEmpty() || cleanHandle.isEmpty()) return
        val newAcc = SocialAccount(
            id = "${platform.shortCode.lowercase()}_${System.currentTimeMillis()}",
            platform = platform.id,
            displayName = cleanName,
            username = cleanHandle,
            followersCount = followers.coerceAtLeast(0L),
            status = "connected",
            tokenHealth = platform.defaultTokenHealth
        )
        updateActiveWorkspace { it.copy(accounts = it.accounts + newAcc) }
        val ws = _uiState.value.activeWorkspace
        val bridgeHint = if (!ws?.backendApiUrl.isNullOrBlank()) {
            " (Cloud Run bridge configured at ${ws?.backendApiUrl})"
        } else ""
        showBanner(true, "Connected ${newAcc.displayName} (${platform.label})$bridgeHint.")
    }

    fun disconnectAccount(accountId: String) {
        if (_uiState.value.isReadOnly) return
        updateActiveWorkspace { it.copy(accounts = it.accounts.filterNot { acc -> acc.id == accountId }) }
        showBanner(true, "Account disconnected from workspace.")
    }

    // ---- Media Pre-Flight ----
    fun processSelectedMedia(uris: List<Uri>, onProcessed: (List<MediaItem>) -> Unit) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingMedia = true) }
            val results = mutableListOf<MediaItem>()
            var lastErr: String? = null
            for (uri in uris) {
                MediaPreFlight.processUri(getApplication(), uri)
                    .onSuccess { results.add(it) }
                    .onFailure { lastErr = it.message }
            }
            _uiState.update { it.copy(isProcessingMedia = false) }
            if (results.isNotEmpty()) {
                onProcessed(results)
                val convertedCount = results.count { it.convertedToJpeg }
                val note = if (convertedCount > 0) " ($convertedCount converted to IG-safe JPEG)" else ""
                showBanner(true, "Processed ${results.size} media file(s)$note.")
            } else if (lastErr != null) {
                showBanner(false, "Media error: $lastErr")
            }
        }
    }

    fun transformMediaAspect(
        item: MediaItem,
        preset: MediaPreFlight.AspectPreset,
        fitMode: MediaPreFlight.FitMode,
        onResult: (MediaItem) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingMedia = true) }
            MediaPreFlight.transformAspectRatio(getApplication(), item, preset, fitMode)
                .onSuccess { transformed ->
                    onResult(transformed)
                    val modeLabel = if (fitMode == MediaPreFlight.FitMode.CENTER_CROP) "Center Crop" else "White Fit"
                    showBanner(true, "Applied ${preset.label} ($modeLabel).")
                }
                .onFailure { err ->
                    showBanner(false, "Resize failed: ${err.message}")
                }
            _uiState.update { it.copy(isProcessingMedia = false) }
        }
    }

    fun applyImageWatermark(
        item: MediaItem,
        text: String,
        position: MediaPreFlight.WatermarkPosition,
        onResult: (MediaItem) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingMedia = true) }
            MediaPreFlight.applyWatermark(getApplication(), item, text, position)
                .onSuccess { updated ->
                    onResult(updated)
                    showBanner(true, "Applied watermark \"$text\" (${position.label}).")
                }
                .onFailure { err ->
                    showBanner(false, "Watermark failed: ${err.message}")
                }
            _uiState.update { it.copy(isProcessingMedia = false) }
        }
    }

    fun autoSaveComposerDraft(draft: ComposerDraft) {
        val ws = _uiState.value.activeWorkspace ?: return
        val isEmpty = draft.caption.isBlank() &&
            draft.hashtagsText.isBlank() &&
            draft.media.isEmpty() &&
            draft.overrides.xCaption.isBlank() &&
            draft.overrides.youtubeTitle.isBlank() &&
            draft.overrides.fbLink.isBlank() &&
            draft.overrides.igAltText.isBlank() &&
            draft.overrides.igFirstComment.isBlank()
        val nextDraft = if (isEmpty) null else draft
        if (ws.composerDraft == nextDraft) return
        updateActiveWorkspace { it.copy(composerDraft = nextDraft) }
    }

    fun clearComposerDraft() {
        updateActiveWorkspace { it.copy(composerDraft = null) }
    }

    fun sendTestReminderNotification() {
        val ctx = getApplication<Application>()
        if (!PostReminderScheduler.hasNotificationPermission(ctx)) {
            showBanner(false, "Enable notification permission to receive scheduled post reminders.")
            return
        }
        val nextPost = _uiState.value.activeWorkspace?.posts
            ?.filter { it.status == "scheduled" }
            ?.minByOrNull { StudioUtils.parseIsoMillis(it.scheduledForIso) ?: Long.MAX_VALUE }
        val text = nextPost?.caption?.takeIf { it.isNotBlank() }
            ?: "Reminders are active! You'll be alerted when scheduled posts are due."
        PostReminderScheduler.showNotificationNow(
            context = ctx,
            postId = "test_reminder_${System.currentTimeMillis()}",
            caption = text,
            title = if (nextPost != null) "Reminder Preview: Scheduled Post" else "CrossPost Studio Reminders Active"
        )
        showBanner(true, "Sent test reminder notification.")
    }

    // ---- Publisher ----
    private fun simulateFanOut(
        workspace: Workspace,
        targetIds: List<String>,
        media: List<MediaItem>,
        existingResults: Map<String, AccountPublishResult> = emptyMap()
    ): Pair<String, Map<String, AccountPublishResult>> {
        val next = existingResults.toMutableMap()
        val hasVideo = media.any { it.type == "video" }
        val nowIso = StudioUtils.nowIsoUtc()

        for (accId in targetIds) {
            val acc = workspace.accounts.firstOrNull { it.id == accId } ?: continue
            if (acc.platform == "youtube" && !hasVideo) {
                next[accId] = AccountPublishResult(
                    accountId = accId,
                    platform = "youtube",
                    displayName = acc.displayName,
                    status = "failed",
                    error = "YouTube Data API v3 requires a video file (MP4/MOV) to publish."
                )
            } else {
                val rid = "${acc.platform}_${System.currentTimeMillis().toString().takeLast(6)}"
                val link = when (acc.platform) {
                    "instagram" -> "https://instagram.com/p/$rid"
                    "facebook" -> "https://facebook.com/$rid"
                    "x" -> "https://x.com/i/web/status/$rid"
                    else -> "https://youtu.be/$rid"
                }
                next[accId] = AccountPublishResult(
                    accountId = accId,
                    platform = acc.platform,
                    displayName = acc.displayName,
                    status = "published",
                    remotePostId = rid,
                    permalink = link,
                    publishedAt = nowIso,
                    insights = PostInsights(
                        reach = Random.nextLong(400L, 2200L),
                        views = Random.nextLong(600L, 3200L),
                        likes = Random.nextLong(25L, 165L),
                        comments = Random.nextLong(3L, 21L),
                        shares = Random.nextLong(2L, 24L),
                        saves = if (acc.platform == "instagram") Random.nextLong(5L, 50L) else 0L,
                        engagementRate = ((Random.nextDouble(4.0, 10.5)) * 100.0).roundToInt() / 100.0,
                        syncedAt = nowIso
                    )
                )
            }
        }
        val okCount = next.values.count { it.status == "published" }
        val failCount = next.values.count { it.status == "failed" }
        val status = when {
            okCount == 0 && failCount > 0 -> "failed"
            okCount > 0 && failCount > 0 -> "partial_failed"
            else -> "published"
        }
        return status to next
    }

    fun publishNow(
        caption: String,
        hashtags: List<String>,
        media: List<MediaItem>,
        targetIds: List<String>,
        overrides: PlatformOverrides
    ) {
        if (_uiState.value.isReadOnly || _uiState.value.isPublishing) return
        val ws = _uiState.value.activeWorkspace ?: return
        if (targetIds.isEmpty()) {
            showBanner(false, "Select at least one target account.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isPublishing = true) }
            delay(400)
            val (status, results) = simulateFanOut(ws, targetIds, media)
            val post = PostRecord(
                id = "post_${System.currentTimeMillis()}",
                caption = caption,
                hashtags = hashtags,
                media = media,
                targetAccountIds = targetIds,
                platformOverrides = overrides,
                status = status,
                createdAt = StudioUtils.nowIsoUtc(),
                results = results
            )
            updateActiveWorkspace { it.copy(posts = listOf(post) + it.posts) }
            _uiState.update {
                it.copy(
                    isPublishing = false,
                    lastPublishedPost = post,
                    banner = BannerMessage(
                        isSuccess = status == "published",
                        text = if (status == "published") {
                            "Published cleanly across all ${targetIds.size} account(s)!"
                        } else {
                            "Finished with partial errors — use \"Retry Failed Accounts\" below."
                        }
                    )
                )
            }
        }
    }

    fun saveDraft(
        caption: String,
        hashtags: List<String>,
        media: List<MediaItem>,
        targetIds: List<String>,
        overrides: PlatformOverrides
    ) {
        if (_uiState.value.isReadOnly) return
        val post = PostRecord(
            id = "post_${System.currentTimeMillis()}",
            caption = caption,
            hashtags = hashtags,
            media = media,
            targetAccountIds = targetIds,
            platformOverrides = overrides,
            status = "draft",
            createdAt = StudioUtils.nowIsoUtc()
        )
        updateActiveWorkspace { it.copy(posts = listOf(post) + it.posts) }
        showBanner(true, "Saved to workspace drafts (offline-persisted).")
    }

    fun schedulePost(
        caption: String,
        hashtags: List<String>,
        media: List<MediaItem>,
        targetIds: List<String>,
        overrides: PlatformOverrides,
        autoQueue: Boolean,
        customIso: String? = null
    ) {
        if (_uiState.value.isReadOnly) return
        val ws = _uiState.value.activeWorkspace ?: return
        if (targetIds.isEmpty()) {
            showBanner(false, "Select at least one account to schedule.")
            return
        }
        val (scheduledIso, displayStr) = if (autoQueue) {
            val slot = StudioUtils.computeNextAvailableSlot(ws.scheduleConfig, ws.posts)
                ?: return showBanner(false, "No open slots available in the next 30 days.")
            slot.iso to slot.localDisplay
        } else {
            val iso = customIso ?: return showBanner(false, "Pick a future date & time first.")
            val ms = StudioUtils.parseIsoMillis(iso) ?: return showBanner(false, "Invalid schedule time.")
            if (ms < System.currentTimeMillis() + 60_000L) {
                return showBanner(false, "Schedule time must be at least 1 minute in the future.")
            }
            iso to StudioUtils.formatDisplayDateTime(iso, ws.scheduleConfig.timezone)
        }
        val post = PostRecord(
            id = "post_${System.currentTimeMillis()}",
            caption = caption,
            hashtags = hashtags,
            media = media,
            targetAccountIds = targetIds,
            platformOverrides = overrides,
            status = "scheduled",
            scheduledForIso = scheduledIso,
            createdAt = StudioUtils.nowIsoUtc()
        )
        updateActiveWorkspace { it.copy(posts = listOf(post) + it.posts) }
        StudioUtils.parseIsoMillis(scheduledIso)?.let { triggerMs ->
            PostReminderScheduler.scheduleReminder(getApplication(), post.id, caption, triggerMs)
        }
        showBanner(true, "Scheduled for $displayStr.")
    }

    fun retryFailedAccounts(post: PostRecord) {
        if (_uiState.value.isReadOnly) return
        val ws = _uiState.value.activeWorkspace ?: return
        val failedIds = post.results.filterValues { it.status == "failed" }.keys.toList()
        if (failedIds.isEmpty()) return
        val (status, nextResults) = simulateFanOut(ws, failedIds, post.media, post.results)
        val updated = post.copy(status = status, results = nextResults)
        updateActiveWorkspace { w ->
            w.copy(posts = w.posts.map { if (it.id == post.id) updated else it })
        }
        _uiState.update {
            it.copy(
                lastPublishedPost = if (it.lastPublishedPost?.id == post.id) updated else it.lastPublishedPost,
                banner = BannerMessage(
                    isSuccess = status == "published",
                    text = if (status == "published") "All previously failed accounts succeeded on retry!"
                    else "Retry completed — attach a video file if retrying YouTube."
                )
            )
        }
    }

    // ---- AI URL Analyzer & Watchlist ----
    fun analyzeUrlWithAi(
        url: String,
        manualCaption: String,
        language: String,
        tone: String,
        creditSource: Boolean,
        customInstructions: String
    ) {
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) return
        val platform = StudioUtils.detectPlatform(cleanUrl)
        val originalText = manualCaption.trim()
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzingAi = true) }
            val result = aiRepository.rewriteContent(
                sourcePlatform = platform,
                sourceAuthor = "",
                sourceUrl = cleanUrl,
                originalCaption = originalText,
                language = language,
                tone = tone,
                creditSource = creditSource,
                customInstructions = customInstructions
            ).copy(originalCaption = originalText.ifBlank { "Source URL: $cleanUrl" })
            val historyEntry = RewriteHistoryEntry(
                id = "rw_${System.currentTimeMillis()}",
                sourceUrl = cleanUrl,
                sourcePlatform = platform,
                originalCaption = result.originalCaption,
                createdAt = StudioUtils.nowIsoUtc(),
                language = language,
                tone = tone,
                selectedVariantCaption = result.variants.firstOrNull()?.caption.orEmpty(),
                hashtags = result.hashtags.all,
                xPost = result.platformReady.xPost,
                youtubeTitle = result.platformReady.youtubeTitle,
                igAltText = result.platformReady.instagramAltText,
                visualSummary = result.visualSummary,
                bestTimeTip = result.bestTimeTip
            )
            updateActiveWorkspace { ws ->
                ws.copy(rewriteHistory = (listOf(historyEntry) + ws.rewriteHistory).take(20))
            }
            _uiState.update {
                it.copy(
                    isAnalyzingAi = false,
                    aiResult = result,
                    aiSourceUrl = cleanUrl,
                    banner = BannerMessage(true, "Sample rewrite saved to history (live Gemini AI requires Firebase).")
                )
            }
        }
    }

    fun repurposeSourcePost(
        post: CachedSourcePost,
        language: String,
        tone: String,
        creditSource: Boolean,
        customInstructions: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzingAi = true) }
            val result = aiRepository.rewriteContent(
                sourcePlatform = post.platform,
                sourceAuthor = post.authorHandle,
                sourceUrl = post.permalink,
                originalCaption = post.caption,
                language = language,
                tone = tone,
                creditSource = creditSource,
                customInstructions = customInstructions
            ).copy(originalCaption = post.caption)
            val historyEntry = RewriteHistoryEntry(
                id = "rw_${System.currentTimeMillis()}",
                sourceUrl = post.permalink,
                sourcePlatform = post.platform,
                originalCaption = post.caption,
                createdAt = StudioUtils.nowIsoUtc(),
                language = language,
                tone = tone,
                selectedVariantCaption = result.variants.firstOrNull()?.caption.orEmpty(),
                hashtags = result.hashtags.all,
                xPost = result.platformReady.xPost,
                youtubeTitle = result.platformReady.youtubeTitle,
                igAltText = result.platformReady.instagramAltText,
                visualSummary = result.visualSummary,
                bestTimeTip = result.bestTimeTip
            )
            updateActiveWorkspace { ws ->
                ws.copy(rewriteHistory = (listOf(historyEntry) + ws.rewriteHistory).take(20))
            }
            _uiState.update {
                it.copy(
                    isAnalyzingAi = false,
                    aiResult = result,
                    aiSourceUrl = post.permalink,
                    banner = BannerMessage(true, "Sample rewrite from ${post.authorHandle} saved to history.")
                )
            }
        }
    }

    fun loadRewriteFromHistory(entry: RewriteHistoryEntry) {
        val restored = AiRewriteResult(
            modelUsed = "history-snapshot",
            isPlaceholder = true,
            visualSummary = entry.visualSummary.ifBlank { "Loaded from rewrite history (${entry.language} • ${entry.tone})" },
            bestTimeTip = entry.bestTimeTip.ifBlank { "Best window: 6:00 PM – 9:00 PM local" },
            variants = listOf(
                CaptionVariant(
                    style = "${entry.tone} (Saved)",
                    hook = entry.selectedVariantCaption.lineSequence().firstOrNull().orEmpty(),
                    caption = entry.selectedVariantCaption
                )
            ),
            hashtags = HashtagGroups(
                highReach = entry.hashtags.take(4),
                niche = entry.hashtags.drop(4).take(4),
                localOrTopic = entry.hashtags.drop(8),
                all = entry.hashtags
            ),
            platformReady = PlatformReadyCopy(
                xPost = entry.xPost,
                youtubeTitle = entry.youtubeTitle,
                instagramAltText = entry.igAltText
            ),
            originalCaption = entry.originalCaption
        )
        _uiState.update {
            it.copy(
                aiResult = restored,
                aiSourceUrl = entry.sourceUrl,
                banner = BannerMessage(true, "Loaded saved rewrite from history.")
            )
        }
    }

    fun deleteRewriteHistoryEntry(entryId: String) {
        if (_uiState.value.isReadOnly) return
        val ws = _uiState.value.activeWorkspace ?: return
        val removed = ws.rewriteHistory.firstOrNull { it.id == entryId } ?: return
        val removedIdx = ws.rewriteHistory.indexOf(removed).coerceAtLeast(0)
        updateActiveWorkspace { it.copy(rewriteHistory = it.rewriteHistory.filterNot { h -> h.id == entryId }) }
        showUndoBanner("Removed rewrite from history.") {
            updateActiveWorkspace { current ->
                if (current.rewriteHistory.any { it.id == removed.id }) current
                else {
                    val m = current.rewriteHistory.toMutableList()
                    m.add(removedIdx.coerceAtMost(m.size), removed)
                    current.copy(rewriteHistory = m)
                }
            }
            showBanner(true, "Restored history entry.")
        }
    }

    fun savePromptPreset(name: String, language: String, tone: String, instruction: String) {
        if (_uiState.value.isReadOnly || name.isBlank()) return
        val preset = PromptPreset(
            id = "voice_${System.currentTimeMillis()}",
            name = name.trim().take(40),
            language = language,
            tone = tone,
            instruction = instruction.trim()
        )
        updateActiveWorkspace { it.copy(promptPresets = listOf(preset) + it.promptPresets) }
        showBanner(true, "Saved brand voice preset \"${preset.name}\".")
    }

    fun deletePromptPreset(presetId: String) {
        if (_uiState.value.isReadOnly) return
        val ws = _uiState.value.activeWorkspace ?: return
        val removed = ws.promptPresets.firstOrNull { it.id == presetId } ?: return
        val removedIdx = ws.promptPresets.indexOf(removed).coerceAtLeast(0)
        updateActiveWorkspace { it.copy(promptPresets = it.promptPresets.filterNot { p -> p.id == presetId }) }
        showUndoBanner("Deleted voice preset \"${removed.name}\".") {
            updateActiveWorkspace { current ->
                if (current.promptPresets.any { it.id == removed.id }) current
                else {
                    val m = current.promptPresets.toMutableList()
                    m.add(removedIdx.coerceAtMost(m.size), removed)
                    current.copy(promptPresets = m)
                }
            }
            showBanner(true, "Restored voice preset \"${removed.name}\".")
        }
    }

    fun addSourceAccount(platform: String, handleOrUrl: String) {
        if (_uiState.value.isReadOnly) return
        val clean = handleOrUrl.trim()
        if (clean.isEmpty()) return
        val handle = if (clean.startsWith("@")) clean else "@${clean.substringAfterLast('/')}"
        val displayName = clean.removePrefix("https://").removePrefix("http://").removePrefix("www.").removePrefix("@")
        val src = SourceAccount(
            id = "src_${System.currentTimeMillis()}",
            platform = platform,
            handleOrUrl = clean,
            displayName = displayName,
            handle = handle,
            followersCount = 45000,
            lastSyncedAt = StudioUtils.nowIsoUtc(),
            cachedPosts = listOf(
                CachedSourcePost(
                    remoteId = "sp_${System.currentTimeMillis()}",
                    platform = platform,
                    authorHandle = handle,
                    mediaType = if (platform == "youtube") "VIDEO" else "REELS",
                    caption = "Latest synced update from $clean: 3 actionable tips to grow your audience faster without burning out.",
                    permalink = if (clean.startsWith("http")) clean else "https://$platform.com/${clean.removePrefix("@")}",
                    likeCount = 2450,
                    commentsCount = 89
                )
            )
        )
        updateActiveWorkspace { it.copy(sources = listOf(src) + it.sources) }
        showBanner(true, "Added ${src.displayName} to Source Watchlist.")
    }

    fun removeSourceAccount(sourceId: String) {
        if (_uiState.value.isReadOnly) return
        updateActiveWorkspace { it.copy(sources = it.sources.filterNot { s -> s.id == sourceId }) }
        showBanner(true, "Removed source account.")
    }

    fun metaQuickPublish(draft: DraftHandoff, autoQueueOnly: Boolean) {
        if (_uiState.value.isReadOnly) {
            showBanner(false, "Viewers have read-only access.")
            return
        }
        val ws = _uiState.value.activeWorkspace ?: return
        val metaAccounts = ws.accounts.filter { it.platform == "instagram" || it.platform == "facebook" }
        if (metaAccounts.isEmpty()) {
            showBanner(false, "Connect at least one Instagram or Facebook Page first.")
            return
        }
        val metaIds = metaAccounts.map { it.id }
        if (autoQueueOnly) {
            schedulePost(draft.caption, draft.hashtags, draft.media, metaIds, draft.overrides, autoQueue = true)
        } else {
            publishNow(draft.caption, draft.hashtags, draft.media, metaIds, draft.overrides)
        }
    }

    // ---- Scheduler ----
    fun saveScheduleConfig(config: ScheduleConfig) {
        if (_uiState.value.isReadOnly) return
        updateActiveWorkspace { it.copy(scheduleConfig = config) }
        showBanner(true, "Recurring auto-queue time slots saved.")
    }

    fun postAction(postId: String, action: String, nextIso: String? = null) {
        if (_uiState.value.isReadOnly) return
        val ws = _uiState.value.activeWorkspace ?: return
        when (action) {
            "delete" -> {
                val removed = ws.posts.firstOrNull { it.id == postId } ?: return
                val removedIdx = ws.posts.indexOf(removed).coerceAtLeast(0)
                PostReminderScheduler.cancelReminder(getApplication(), postId)
                updateActiveWorkspace { it.copy(posts = it.posts.filterNot { p -> p.id == postId }) }
                showUndoBanner("Post deleted.") {
                    updateActiveWorkspace { current ->
                        if (current.posts.any { it.id == removed.id }) current
                        else {
                            val mutable = current.posts.toMutableList()
                            mutable.add(removedIdx.coerceAtMost(mutable.size), removed)
                            current.copy(posts = mutable)
                        }
                    }
                    if (removed.status == "scheduled") {
                        StudioUtils.parseIsoMillis(removed.scheduledForIso)?.let { ms ->
                            PostReminderScheduler.scheduleReminder(getApplication(), removed.id, removed.caption, ms)
                        }
                    }
                    showBanner(true, "Post restored.")
                }
            }
            "move_to_draft" -> {
                PostReminderScheduler.cancelReminder(getApplication(), postId)
                updateActiveWorkspace { w ->
                    w.copy(posts = w.posts.map { if (it.id == postId) it.copy(status = "draft", scheduledForIso = null) else it })
                }
                showBanner(true, "Moved back to drafts.")
            }
            "reschedule" -> {
                val target = ws.posts.firstOrNull { it.id == postId }
                updateActiveWorkspace { w ->
                    w.copy(posts = w.posts.map { if (it.id == postId) it.copy(status = "scheduled", scheduledForIso = nextIso) else it })
                }
                if (nextIso != null) {
                    StudioUtils.parseIsoMillis(nextIso)?.let { ms ->
                        PostReminderScheduler.scheduleReminder(getApplication(), postId, target?.caption.orEmpty(), ms)
                    }
                }
                showBanner(true, "Post rescheduled.")
            }
            "publish_now" -> {
                val target = ws.posts.firstOrNull { it.id == postId } ?: return
                PostReminderScheduler.cancelReminder(getApplication(), postId)
                val (status, results) = simulateFanOut(ws, target.targetAccountIds, target.media)
                updateActiveWorkspace { w ->
                    w.copy(posts = w.posts.map {
                        if (it.id == postId) it.copy(status = status, scheduledForIso = null, results = results) else it
                    })
                }
                showBanner(true, "Published immediately!")
            }
        }
    }

    // ---- Analytics ----
    fun syncInsights() {
        if (_uiState.value.isReadOnly) {
            showBanner(false, "Viewers cannot trigger manual insights syncs.")
            return
        }
        val elapsed = System.currentTimeMillis() - _uiState.value.lastInsightsSyncMs
        if (_uiState.value.lastInsightsSyncMs > 0L && elapsed < 15_000L) {
            showBanner(false, "Sync cooldown active (15s) to protect rate limits.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingInsights = true) }
            delay(500)
            val nowIso = StudioUtils.nowIsoUtc()
            updateActiveWorkspace { ws ->
                ws.copy(
                    posts = ws.posts.map { p ->
                        if (p.results.isEmpty()) p
                        else p.copy(
                            results = p.results.mapValues { (_, r) ->
                                val ins = r.insights
                                if (r.status == "published" && ins != null) {
                                    val bump = Random.nextLong(25L, 145L)
                                    r.copy(
                                        insights = ins.copy(
                                            reach = ins.reach + bump,
                                            views = ins.views + (bump * 1.4).roundToInt(),
                                            likes = ins.likes + (bump * 0.08).roundToInt(),
                                            comments = ins.comments + Random.nextLong(0L, 4L),
                                            syncedAt = nowIso
                                        )
                                    )
                                } else r
                            }
                        )
                    }
                )
            }
            _uiState.update {
                it.copy(
                    isSyncingInsights = false,
                    lastInsightsSyncMs = System.currentTimeMillis(),
                    banner = BannerMessage(true, "Synced fresh reach, views, likes & comments (local snapshot).")
                )
            }
        }
    }

    // ---- Presets, Team & Backup ----
    fun savePreset(name: String, accountIds: List<String>, rawTags: String) {
        if (_uiState.value.isReadOnly || name.isBlank() || accountIds.isEmpty()) return
        val tags = rawTags.split(Regex("[\\s,]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { if (it.startsWith("#")) it else "#$it" }
        val preset = PublishPreset(
            id = "preset_${System.currentTimeMillis()}",
            name = name.trim().take(60),
            accountIds = accountIds,
            defaultHashtags = tags
        )
        updateActiveWorkspace { it.copy(presets = listOf(preset) + it.presets) }
        showBanner(true, "Saved preset \"${preset.name}\".")
    }

    fun deletePreset(presetId: String) {
        if (_uiState.value.isReadOnly) return
        val ws = _uiState.value.activeWorkspace ?: return
        val removed = ws.presets.firstOrNull { it.id == presetId } ?: return
        val removedIdx = ws.presets.indexOf(removed).coerceAtLeast(0)
        updateActiveWorkspace { it.copy(presets = it.presets.filterNot { p -> p.id == presetId }) }
        showUndoBanner("Deleted preset \"${removed.name}\".") {
            updateActiveWorkspace { current ->
                if (current.presets.any { it.id == removed.id }) current
                else {
                    val mutable = current.presets.toMutableList()
                    mutable.add(removedIdx.coerceAtMost(mutable.size), removed)
                    current.copy(presets = mutable)
                }
            }
            showBanner(true, "Restored preset \"${removed.name}\".")
        }
    }

    fun inviteMember(email: String, role: String) {
        if (!_uiState.value.isOwner) return
        val clean = email.trim().lowercase()
        if (clean.isEmpty()) return
        updateActiveWorkspace {
            it.copy(pendingInvites = it.pendingInvites + PendingInvite(clean, role, StudioUtils.nowIsoUtc()))
        }
        showBanner(true, "Invite queued for $clean as $role.")
    }

    fun cancelInvite(email: String) {
        if (!_uiState.value.isOwner) return
        updateActiveWorkspace { it.copy(pendingInvites = it.pendingInvites.filterNot { inv -> inv.email == email }) }
    }

    fun applyRestoredBackup(backup: StudioUtils.ParsedBackup, convertPastToDraft: Boolean) {
        if (!_uiState.value.isOwner) return
        var demoted = 0
        val safePresets = backup.presets.map { it.copy(id = StudioUtils.sanitizeDocId(it.id, "preset")) }
        val safeSources = backup.sources.map { it.copy(id = StudioUtils.sanitizeDocId(it.id, "src")) }
        val safePosts = backup.posts.map { p ->
            var status = if (p.status == "publishing") "draft" else p.status.ifBlank { "draft" }
            var iso = p.scheduledForIso
            val ms = StudioUtils.parseIsoMillis(iso)
            if (status == "scheduled" && convertPastToDraft && ms != null && ms < System.currentTimeMillis() + 60_000L) {
                status = "draft"
                iso = null
                demoted++
            }
            p.copy(id = StudioUtils.sanitizeDocId(p.id, "post"), status = status, scheduledForIso = iso)
        }
        updateActiveWorkspace { ws ->
            ws.copy(
                scheduleConfig = backup.scheduleConfig ?: ws.scheduleConfig,
                presets = safePresets,
                sources = safeSources,
                posts = safePosts
            )
        }
        showBanner(
            true,
            "Restored ${safePosts.size} posts & ${safePresets.size} presets ($demoted expired schedules demoted to drafts)."
        )
    }

    fun saveAndTestBackendUrl(rawUrl: String) {
        if (!_uiState.value.isOwner) return
        val clean = rawUrl.trim().trimEnd('/')
        updateActiveWorkspace { it.copy(backendApiUrl = clean) }
        if (clean.isEmpty()) {
            showBanner(true, "Cleared Cloud Run URL — running in offline Studio mode.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingBridge = true) }
            StudioUtils.testBackendHealth(clean)
                .onSuccess { msg -> showBanner(true, msg) }
                .onFailure { err -> showBanner(false, "Saved URL, health check failed (${err.message}).") }
            _uiState.update { it.copy(isTestingBridge = false) }
        }
    }
}
