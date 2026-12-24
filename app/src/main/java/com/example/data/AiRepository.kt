package com.example.data

import com.example.model.AiRewriteResult
import com.example.model.CaptionVariant
import com.example.model.HashtagGroups
import com.example.model.PlatformReadyCopy
import kotlinx.coroutines.delay

/**
 * Abstraction layer for generative caption rewriting and URL repurposing.
 * When Firebase AI Logic is enabled, swap PlaceholderAiRepository for a Gemini-backed implementation.
 */
interface AiRepository {
    suspend fun rewriteContent(
        sourcePlatform: String,
        sourceAuthor: String,
        sourceUrl: String,
        originalCaption: String,
        language: String,
        tone: String,
        creditSource: Boolean,
        customInstructions: String
    ): AiRewriteResult
}

/**
 * Clearly labeled placeholder implementation used when Firebase setup was declined.
 * Makes zero direct network or API-key calls.
 */
class PlaceholderAiRepository : AiRepository {
    override suspend fun rewriteContent(
        sourcePlatform: String,
        sourceAuthor: String,
        sourceUrl: String,
        originalCaption: String,
        language: String,
        tone: String,
        creditSource: Boolean,
        customInstructions: String
    ): AiRewriteResult {
        delay(350)
        val topic = (originalCaption.ifBlank { sourceUrl }.ifBlank { "creator workflow" }).take(90)
        val creditLine = if (creditSource && sourceAuthor.isNotBlank()) "\n\nCredit: $sourceAuthor" else ""
        val customNote = if (customInstructions.isNotBlank()) "\n$customInstructions" else ""

        val variants = when (language.lowercase()) {
            "hinglish" -> listOf(
                CaptionVariant(
                    style = "Short & Punchy (Sample)",
                    hook = "Ye manual kaam roz karna band karo!",
                    caption = "Ye manual kaam roz karna band karo!\n\n$topic ko ek click mein sabhi channels par publish karne ka smart tareeka.$customNote$creditLine"
                ),
                CaptionVariant(
                    style = "Storytelling (Sample)",
                    hook = "Har creator ka sabse zyada time repeat uploads mein jata hai.",
                    caption = "Har creator ka sabse zyada time repeat uploads mein jata hai.\n\nJab humne $topic ko analyze kiya, tab ek simple batch system ne ghanton bacha diye.$customNote$creditLine"
                ),
                CaptionVariant(
                    style = "Engagement Question (Sample)",
                    hook = "Creators ke liye ek quick sawal:",
                    caption = "Creators ke liye ek quick sawal:\n\nAap $topic ko IG aur FB par kaise manage karte ho? Comments mein batao!$customNote$creditLine"
                )
            )
            "hindi" -> listOf(
                CaptionVariant(
                    style = "Short & Punchy (Sample)",
                    hook = "हर दिन वही काम बार-बार करना बंद करें।",
                    caption = "हर दिन वही काम बार-बार करना बंद करें।\n\n$topic को एक ही क्लिक में सभी चैनलों पर शेयर करने का आसान तरीका।$customNote$creditLine"
                ),
                CaptionVariant(
                    style = "Storytelling (Sample)",
                    hook = "ज्यादातर क्रिएटर्स का समय मैनुअल अपलोड में खर्च होता है।",
                    caption = "ज्यादातर क्रिएटर्स का समय मैनुअल अपलोड में खर्च होता है।\n\n$topic के लिए एक स्मार्ट सिस्टम बनाकर आप हर हफ्ते कई घंटे बचा सकते हैं।$customNote$creditLine"
                ),
                CaptionVariant(
                    style = "Engagement Question (Sample)",
                    hook = "क्रिएटर्स के लिए एक सवाल:",
                    caption = "क्रिएटर्स के लिए एक सवाल:\n\nआप $topic के लिए कौन-सा वर्कफ़्लो इस्तेमाल करते हैं? नीचे कमेंट करें!$customNote$creditLine"
                )
            )
            else -> listOf(
                CaptionVariant(
                    style = "Short & Punchy (Sample)",
                    hook = "Stop doing this manually every single day.",
                    caption = "Stop doing this manually every single day.\n\nHere is the faster way to handle $topic across all your channels at once.$customNote$creditLine"
                ),
                CaptionVariant(
                    style = "Storytelling (Sample)",
                    hook = "Most creators burn hours repeating the same upload steps.",
                    caption = "Most creators burn hours repeating the same upload steps.\n\nWhen we looked closer at $topic, the real unlock was simplifying the workflow into one repeatable system.$customNote$creditLine"
                ),
                CaptionVariant(
                    style = "Engagement Question (Sample)",
                    hook = "Quick question for fellow creators:",
                    caption = "Quick question for fellow creators:\n\nHow are you currently handling $topic across Instagram and Facebook? Drop your setup below!$customNote$creditLine"
                )
            )
        }

        val highReach = listOf("#socialmedia", "#contentcreator", "#reelsindia", "#digitalmarketing", "#growth")
        val niche = listOf("#crossposting", "#creatorworkflow", "#socialmediatips", "#contentstrategy", "#automation", "#branding")
        val local = listOf("#indiacreators", "#buildinpublic", "#creatorstudio", "#smartscheduling")

        return AiRewriteResult(
            modelUsed = "Sample Preview (Firebase Required)",
            isPlaceholder = true,
            visualSummary = "[Sample] $sourcePlatform content adapted for $language • $tone tone.",
            bestTimeTip = "2:00 PM or 8:00 PM IST for peak Instagram & Facebook reach",
            variants = variants,
            hashtags = HashtagGroups(
                highReach = highReach,
                niche = niche,
                localOrTopic = local,
                all = (highReach + niche + local).distinct()
            ),
            platformReady = PlatformReadyCopy(
                xPost = "Faster workflow for ${topic.take(120)} — publish once across every channel. #buildinpublic #creators",
                youtubeTitle = "${topic.take(60)} (Workflow Breakdown)",
                instagramAltText = "Social graphic highlighting ${topic.take(75)} for content creators."
            )
        )
    }
}
