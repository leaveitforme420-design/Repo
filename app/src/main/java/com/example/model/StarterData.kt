package com.example.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong
import kotlin.math.sin

object StarterData {
    fun generate14DaySeries(baseIg: Double, baseFb: Double): List<DailyMetric> {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Kolkata")
        }
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata"))
        val list = mutableListOf<DailyMetric>()
        for (i in 29 downTo 0) {
            val day = cal.clone() as Calendar
            day.add(Calendar.DAY_OF_YEAR, -i)
            val wave = sin(i * 0.65) * 0.22 + 1.0
            val idx = 29 - i
            val igReach = (baseIg * wave + idx * 95.0).roundToLong()
            val fbReach = (baseFb * (1.15 - (wave - 1.0) * 0.5) + idx * 65.0).roundToLong()
            val xReach = (baseFb * 0.52 * (0.95 + sin(i * 0.9) * 0.18) + idx * 35.0).roundToLong()
            val ytReach = (baseIg * 0.78 * (1.05 + sin(i * 0.45) * 0.2) + idx * 70.0).roundToLong()
            val total = igReach + fbReach + xReach + ytReach
            list.add(
                DailyMetric(
                    date = sdf.format(day.time),
                    instagramReach = igReach,
                    facebookReach = fbReach,
                    xReach = xReach,
                    youtubeReach = ytReach,
                    totalReach = total,
                    views = (total * 1.42).roundToLong(),
                    engagements = (total * 0.082).roundToLong()
                )
            )
        }
        return list
    }

    val initialWorkspaces: List<Workspace> by lazy {
        listOf(
            Workspace(
                id = "ws_main_brand",
                name = "Main Brand Studio",
                timezone = "Asia/Kolkata",
                defaultLanguage = "English",
                defaultTone = "Viral & Engaging",
                backendApiUrl = "",
                scheduleConfig = ScheduleConfig(
                    timezone = "Asia/Kolkata",
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
                    times = listOf("09:00", "14:00", "20:00")
                ),
                accounts = listOf(
                    SocialAccount("ig_main_1", "instagram", "Main Brand Official", "@mainbrand.in", 42800),
                    SocialAccount("ig_main_2", "instagram", "Brand Reels Hub", "@brandreelshub", 18400),
                    SocialAccount("fb_main_1", "facebook", "Main Brand Page", "fb.com/mainbrandin", 31200),
                    SocialAccount("fb_main_2", "facebook", "Main Brand Community", "fb.com/mainbrandhub", 12900),
                    SocialAccount("x_main_1", "x", "Main Brand", "@mainbrandhq", 22100, tokenHealth = "Active • Auto-Refresh"),
                    SocialAccount("yt_main_1", "youtube", "Main Brand TV", "@MainBrandTV", 54600, tokenHealth = "Active • Auto-Refresh")
                ),
                presets = listOf(
                    PublishPreset(
                        id = "preset_meta_all",
                        name = "All IG & FB Pages",
                        accountIds = listOf("ig_main_1", "ig_main_2", "fb_main_1", "fb_main_2"),
                        defaultHashtags = listOf("#mainbrand", "#creatorworkflow", "#dailyupdates")
                    ),
                    PublishPreset(
                        id = "preset_hindi_reels",
                        name = "Reels + Shorts Blast",
                        accountIds = listOf("ig_main_2", "yt_main_1"),
                        defaultHashtags = listOf("#reelsindia", "#youtubeshorts", "#trending")
                    )
                ),
                captionTemplates = listOf(
                    CaptionTemplate(
                        id = "tpl_launch",
                        title = "Product / Feature Drop",
                        body = "Just shipped something new!\n\nHere is what changed and how it saves you time every day:\n- Faster workflow\n- Cleaner experience\n- Built from your feedback\n\nTap the link in bio and tell us what you think.",
                        defaultHashtags = listOf("#productlaunch", "#buildinpublic", "#newfeature")
                    ),
                    CaptionTemplate(
                        id = "tpl_tip",
                        title = "3-Step Creator Tip",
                        body = "Save this post for your next content batch:\n\n1. Write one clear hook\n2. Repurpose across IG, FB, X & Shorts\n3. Queue your peak 2 PM & 8 PM slots\n\nWhich step do you skip most often?",
                        defaultHashtags = listOf("#creatorworkflow", "#socialmediatips", "#contentbatch")
                    ),
                    CaptionTemplate(
                        id = "tpl_question",
                        title = "Community Question",
                        body = "Quick poll for our community:\n\nWhat is the ONE workflow bottleneck slowing down your publishing this week? Drop your answer below.",
                        defaultHashtags = listOf("#community", "#creatorlife", "#askcreators")
                    )
                ),
                hashtagPacks = listOf(
                    HashtagPack(
                        id = "pack_growth",
                        name = "Growth & Reach",
                        hashtags = listOf("#socialmedia", "#contentcreator", "#digitalmarketing", "#creatorgrowth", "#reelsindia")
                    ),
                    HashtagPack(
                        id = "pack_build",
                        name = "Build in Public",
                        hashtags = listOf("#buildinpublic", "#indiehackers", "#devtools", "#workflowautomation", "#makers")
                    ),
                    HashtagPack(
                        id = "pack_shorts",
                        name = "Reels & Shorts",
                        hashtags = listOf("#reels", "#youtubeshorts", "#shortformvideo", "#trendingnow", "#viralreels")
                    )
                ),
                sources = listOf(
                    SourceAccount(
                        id = "src_ig_1",
                        platform = "instagram",
                        handleOrUrl = "@techcreators.daily",
                        displayName = "Tech Creators Daily",
                        handle = "@techcreators.daily",
                        followersCount = 185000,
                        lastSyncedAt = "2026-12-24T03:00:00Z",
                        cachedPosts = listOf(
                            CachedSourcePost(
                                remoteId = "ig_src_101",
                                platform = "instagram",
                                authorHandle = "@techcreators.daily",
                                mediaType = "CAROUSEL_ALBUM",
                                caption = "5 workflow automations every solo creator should set up before 2027. Stop manually uploading the same video 6 times a day.",
                                permalink = "https://instagram.com/p/demo101",
                                likeCount = 4820,
                                commentsCount = 194
                            ),
                            CachedSourcePost(
                                remoteId = "ig_src_102",
                                platform = "instagram",
                                authorHandle = "@techcreators.daily",
                                mediaType = "REELS",
                                caption = "Why consistent 2:00 PM & 8:00 PM IST posting slots outperformed random uploads by 3.1x in our 30-day test.",
                                permalink = "https://instagram.com/reel/demo102",
                                likeCount = 9120,
                                commentsCount = 312
                            )
                        )
                    ),
                    SourceAccount(
                        id = "src_yt_1",
                        platform = "youtube",
                        handleOrUrl = "https://youtube.com/@CreatorLabHQ",
                        displayName = "Creator Lab HQ",
                        handle = "@CreatorLabHQ",
                        followersCount = 310000,
                        lastSyncedAt = "2026-12-24T02:30:00Z",
                        cachedPosts = listOf(
                            CachedSourcePost(
                                remoteId = "yt_src_201",
                                platform = "youtube",
                                authorHandle = "@CreatorLabHQ",
                                mediaType = "VIDEO",
                                caption = "How to repurpose 1 YouTube Short into Instagram Reels, Facebook Posts, and X threads in under 5 minutes using AI.",
                                permalink = "https://youtube.com/watch?v=demo201",
                                likeCount = 6400,
                                commentsCount = 240
                            )
                        )
                    )
                ),
                posts = listOf(
                    PostRecord(
                        id = "post_pub_1",
                        caption = "We just streamlined our entire social publishing pipeline — 1 click, 4 Meta accounts, zero tab switching. What tool saves you the most time this week?",
                        hashtags = listOf("#buildinpublic", "#socialmediatips", "#creatorworkflow", "#reelsindia"),
                        targetAccountIds = listOf("ig_main_1", "ig_main_2", "fb_main_1", "fb_main_2"),
                        status = "published",
                        createdAt = "2026-12-22T08:30:00Z",
                        results = mapOf(
                            "ig_main_1" to AccountPublishResult(
                                accountId = "ig_main_1",
                                platform = "instagram",
                                displayName = "Main Brand Official",
                                status = "published",
                                remotePostId = "180291827361",
                                permalink = "https://instagram.com/p/C9xDemo1",
                                publishedAt = "2026-12-22T08:31:00Z",
                                insights = PostInsights(14820, 21450, 1240, 86, 142, 318, 12.05, "2026-12-24T03:15:00Z")
                            ),
                            "ig_main_2" to AccountPublishResult(
                                accountId = "ig_main_2",
                                platform = "instagram",
                                displayName = "Brand Reels Hub",
                                status = "published",
                                remotePostId = "180291827362",
                                permalink = "https://instagram.com/p/C9xDemo2",
                                publishedAt = "2026-12-22T08:31:02Z",
                                insights = PostInsights(7450, 11200, 590, 41, 65, 129, 11.07, "2026-12-24T03:15:00Z")
                            ),
                            "fb_main_1" to AccountPublishResult(
                                accountId = "fb_main_1",
                                platform = "facebook",
                                displayName = "Main Brand Page",
                                status = "published",
                                remotePostId = "1029384756_991",
                                permalink = "https://facebook.com/1029384756_991",
                                publishedAt = "2026-12-22T08:31:03Z",
                                insights = PostInsights(9840, 13100, 615, 54, 88, 0, 7.69, "2026-12-24T03:15:00Z")
                            ),
                            "fb_main_2" to AccountPublishResult(
                                accountId = "fb_main_2",
                                platform = "facebook",
                                displayName = "Main Brand Community",
                                status = "published",
                                remotePostId = "1029384756_992",
                                permalink = "https://facebook.com/1029384756_992",
                                publishedAt = "2026-12-22T08:31:04Z",
                                insights = PostInsights(4120, 5600, 280, 29, 31, 0, 8.25, "2026-12-24T03:15:00Z")
                            )
                        )
                    ),
                    PostRecord(
                        id = "post_sched_1",
                        caption = "Holiday Creator Checklist: batch your captions on Sunday, auto-queue your 2 PM & 8 PM IST slots, and let the scheduler handle the rest.",
                        hashtags = listOf("#contentcalendar", "#automation", "#digitalmarketing"),
                        targetAccountIds = listOf("ig_main_1", "fb_main_1", "x_main_1"),
                        status = "scheduled",
                        scheduledForIso = "2026-12-25T14:30:00Z",
                        createdAt = "2026-12-23T11:00:00Z"
                    ),
                    PostRecord(
                        id = "post_draft_1",
                        caption = "Draft note: Share behind-the-scenes breakdown of how we convert PNGs to Instagram-safe JPEG automatically before publishing.",
                        hashtags = listOf("#devtools", "#indiehackers"),
                        targetAccountIds = listOf("ig_main_1", "x_main_1"),
                        status = "draft",
                        createdAt = "2026-12-23T15:00:00Z"
                    )
                ),
                members = listOf(
                    WorkspaceMember("user_owner", "You (Owner)", "owner@mainbrand.in", "owner"),
                    WorkspaceMember("user_editor", "Aarav Sharma", "aarav@mainbrand.in", "editor"),
                    WorkspaceMember("user_viewer", "Priya Nair", "priya@mainbrand.in", "viewer")
                ),
                pendingInvites = listOf(
                    PendingInvite("social.intern@mainbrand.in", "editor", "2026-12-23T10:00:00Z")
                ),
                dailyTrend = generate14DaySeries(4200.0, 2900.0)
            ),
            Workspace(
                id = "ws_creator_net",
                name = "Creator Network",
                timezone = "Asia/Kolkata",
                defaultLanguage = "Hinglish",
                defaultTone = "Casual & Friendly",
                backendApiUrl = "",
                scheduleConfig = ScheduleConfig(
                    timezone = "Asia/Kolkata",
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6),
                    times = listOf("11:00", "19:30")
                ),
                accounts = listOf(
                    SocialAccount("ig_cn_1", "instagram", "Creator Network IN", "@creatornetwork.in", 65200),
                    SocialAccount("fb_cn_1", "facebook", "Creator Network Official", "fb.com/creatornetworkin", 28900)
                ),
                presets = listOf(
                    PublishPreset(
                        id = "preset_cn_all",
                        name = "Network Meta Blast",
                        accountIds = listOf("ig_cn_1", "fb_cn_1"),
                        defaultHashtags = listOf("#creatornetwork", "#indiacreators")
                    )
                ),
                members = listOf(
                    WorkspaceMember("user_owner", "You (Owner)", "owner@mainbrand.in", "owner")
                ),
                dailyTrend = generate14DaySeries(6100.0, 3800.0)
            )
        )
    }
}
