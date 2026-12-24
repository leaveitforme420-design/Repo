package com.example.model

import androidx.annotation.Keep
import com.squareup.moshi.JsonClass

enum class PlatformType(
    val id: String,
    val label: String,
    val shortCode: String,
    val defaultTokenHealth: String
) {
    INSTAGRAM("instagram", "Instagram", "IG", "Active • Permanent Page Token"),
    FACEBOOK("facebook", "Facebook Page", "FB", "Active • Permanent Page Token"),
    X("x", "X (Twitter)", "X", "Active • Auto-Refresh"),
    YOUTUBE("youtube", "YouTube", "YT", "Active • Auto-Refresh");

    companion object {
        fun fromId(raw: String): PlatformType =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: INSTAGRAM
    }
}

enum class WorkspaceRole(val id: String, val label: String) {
    OWNER("owner", "Owner"),
    EDITOR("editor", "Editor"),
    VIEWER("viewer", "Viewer")
}

enum class AppTab(val id: String, val label: String, val shortLabel: String) {
    ACCOUNTS("accounts", "Connected Accounts", "Accounts"),
    COMPOSE("compose", "1-Click Publisher", "Publish"),
    REPURPOSE("repurpose", "URL & Source AI", "AI"),
    QUEUE("queue", "Smart Scheduler", "Queue"),
    ANALYTICS("analytics", "Analytics & Insights", "Analytics"),
    SETTINGS("settings", "Presets & Backup", "Settings")
}

@Keep
@JsonClass(generateAdapter = true)
data class SocialAccount(
    val id: String = "",
    val platform: String = "instagram",
    val displayName: String = "",
    val username: String = "",
    val followersCount: Long = 0L,
    val status: String = "connected",
    val tokenHealth: String = "Active • Permanent Page Token"
) {
    val platformType: PlatformType get() = PlatformType.fromId(platform)
}

@Keep
@JsonClass(generateAdapter = true)
data class PublishPreset(
    val id: String = "",
    val name: String = "",
    val accountIds: List<String> = emptyList(),
    val defaultHashtags: List<String> = emptyList()
)

@Keep
@JsonClass(generateAdapter = true)
data class CachedSourcePost(
    val remoteId: String = "",
    val platform: String = "instagram",
    val authorHandle: String = "",
    val mediaType: String = "REELS",
    val caption: String = "",
    val permalink: String = "",
    val likeCount: Long = 0L,
    val commentsCount: Long = 0L
)

@Keep
@JsonClass(generateAdapter = true)
data class SourceAccount(
    val id: String = "",
    val platform: String = "instagram",
    val handleOrUrl: String = "",
    val displayName: String = "",
    val handle: String = "",
    val followersCount: Long = 0L,
    val lastSyncedAt: String = "",
    val cachedPosts: List<CachedSourcePost> = emptyList()
)

@Keep
@JsonClass(generateAdapter = true)
data class MediaItem(
    val id: String = "",
    val type: String = "image",
    val name: String = "",
    val mimeType: String = "image/jpeg",
    val sizeBytes: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val localUri: String = "",
    val convertedToJpeg: Boolean = false,
    val instagramAspectSafe: Boolean = true
)

@Keep
@JsonClass(generateAdapter = true)
data class PostInsights(
    val reach: Long = 0L,
    val views: Long = 0L,
    val likes: Long = 0L,
    val comments: Long = 0L,
    val shares: Long = 0L,
    val saves: Long = 0L,
    val engagementRate: Double = 0.0,
    val syncedAt: String = ""
)

@Keep
@JsonClass(generateAdapter = true)
data class AccountPublishResult(
    val accountId: String = "",
    val platform: String = "instagram",
    val displayName: String = "",
    val status: String = "published",
    val remotePostId: String? = null,
    val permalink: String? = null,
    val publishedAt: String? = null,
    val error: String? = null,
    val insights: PostInsights? = null
)

@Keep
@JsonClass(generateAdapter = true)
data class PlatformOverrides(
    val youtubeTitle: String = "",
    val youtubePrivacy: String = "public",
    val xCaption: String = "",
    val fbLink: String = "",
    val igAltText: String = "",
    val igFirstComment: String = ""
)

@Keep
@JsonClass(generateAdapter = true)
data class PostRecord(
    val id: String = "",
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val media: List<MediaItem> = emptyList(),
    val targetAccountIds: List<String> = emptyList(),
    val platformOverrides: PlatformOverrides = PlatformOverrides(),
    val status: String = "draft",
    val scheduledForIso: String? = null,
    val createdAt: String = "",
    val results: Map<String, AccountPublishResult> = emptyMap()
)

@Keep
@JsonClass(generateAdapter = true)
data class ScheduleConfig(
    val timezone: String = "Asia/Kolkata",
    val daysOfWeek: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),
    val times: List<String> = listOf("09:00", "14:00", "20:00")
)

@Keep
@JsonClass(generateAdapter = true)
data class WorkspaceMember(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = "owner"
)

@Keep
@JsonClass(generateAdapter = true)
data class PendingInvite(
    val email: String = "",
    val role: String = "editor",
    val invitedAt: String = ""
)

@Keep
@JsonClass(generateAdapter = true)
data class DailyMetric(
    val date: String = "",
    val instagramReach: Long = 0L,
    val facebookReach: Long = 0L,
    val xReach: Long = 0L,
    val youtubeReach: Long = 0L,
    val totalReach: Long = 0L,
    val views: Long = 0L,
    val engagements: Long = 0L
)

@Keep
@JsonClass(generateAdapter = true)
data class CaptionTemplate(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val defaultHashtags: List<String> = emptyList()
)

@Keep
@JsonClass(generateAdapter = true)
data class HashtagPack(
    val id: String = "",
    val name: String = "",
    val hashtags: List<String> = emptyList()
)

@Keep
@JsonClass(generateAdapter = true)
data class PromptPreset(
    val id: String = "",
    val name: String = "",
    val language: String = "English",
    val tone: String = "Viral & Engaging",
    val instruction: String = ""
)

@Keep
@JsonClass(generateAdapter = true)
data class RewriteHistoryEntry(
    val id: String = "",
    val sourceUrl: String = "",
    val sourcePlatform: String = "instagram",
    val originalCaption: String = "",
    val createdAt: String = "",
    val language: String = "English",
    val tone: String = "Viral & Engaging",
    val selectedVariantCaption: String = "",
    val hashtags: List<String> = emptyList(),
    val xPost: String = "",
    val youtubeTitle: String = "",
    val igAltText: String = "",
    val visualSummary: String = "",
    val bestTimeTip: String = ""
)

@Keep
@JsonClass(generateAdapter = true)
data class ComposerDraft(
    val caption: String = "",
    val hashtagsText: String = "",
    val media: List<MediaItem> = emptyList(),
    val targetAccountIds: List<String> = emptyList(),
    val overrides: PlatformOverrides = PlatformOverrides(),
    val updatedAtMs: Long = 0L
)

@Keep
@JsonClass(generateAdapter = true)
data class Workspace(
    val id: String = "",
    val name: String = "",
    val timezone: String = "Asia/Kolkata",
    val defaultLanguage: String = "English",
    val defaultTone: String = "Viral & Engaging",
    val backendApiUrl: String = "",
    val scheduleConfig: ScheduleConfig = ScheduleConfig(),
    val accounts: List<SocialAccount> = emptyList(),
    val presets: List<PublishPreset> = emptyList(),
    val captionTemplates: List<CaptionTemplate> = emptyList(),
    val hashtagPacks: List<HashtagPack> = emptyList(),
    val promptPresets: List<PromptPreset> = emptyList(),
    val rewriteHistory: List<RewriteHistoryEntry> = emptyList(),
    val composerDraft: ComposerDraft? = null,
    val sources: List<SourceAccount> = emptyList(),
    val posts: List<PostRecord> = emptyList(),
    val members: List<WorkspaceMember> = emptyList(),
    val pendingInvites: List<PendingInvite> = emptyList(),
    val dailyTrend: List<DailyMetric> = emptyList()
)

data class CaptionVariant(
    val style: String,
    val hook: String,
    val caption: String
)

data class HashtagGroups(
    val highReach: List<String>,
    val niche: List<String>,
    val localOrTopic: List<String>,
    val all: List<String>
)

data class PlatformReadyCopy(
    val xPost: String,
    val youtubeTitle: String,
    val instagramAltText: String
)

data class AiRewriteResult(
    val modelUsed: String,
    val isPlaceholder: Boolean,
    val visualSummary: String,
    val bestTimeTip: String,
    val variants: List<CaptionVariant>,
    val hashtags: HashtagGroups,
    val platformReady: PlatformReadyCopy,
    val originalCaption: String = ""
)

data class DraftHandoff(
    val caption: String,
    val hashtags: List<String>,
    val media: List<MediaItem> = emptyList(),
    val overrides: PlatformOverrides = PlatformOverrides(),
    val targetAccountIds: List<String> = emptyList(),
    val editingPostId: String? = null,
    val editingStatusLabel: String? = null,
    val editingScheduledForIso: String? = null
)

data class StudioUser(
    val name: String,
    val email: String,
    val mode: String = "Local Offline Profile"
)

data class BannerMessage(
    val isSuccess: Boolean,
    val text: String,
    val actionLabel: String? = null
)
