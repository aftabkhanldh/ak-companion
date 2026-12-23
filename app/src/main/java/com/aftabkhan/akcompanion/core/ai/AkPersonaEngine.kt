package com.aftabkhan.akcompanion.core.ai

import com.aftabkhan.akcompanion.core.data.local.MemoryEntity
import com.aftabkhan.akcompanion.core.model.CompanionMode
import com.aftabkhan.akcompanion.core.model.MemoryCategories
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AkPersonaEngine {

    fun buildSystemPrompt(
        mode: CompanionMode,
        pinnedMemories: List<MemoryEntity>,
        recentMemories: List<MemoryEntity>,
        voiceLocaleTag: String
    ): String {
        val nowFmt = SimpleDateFormat("EEEE, d MMMM yyyy, HH:mm", Locale("en", "IN")).format(Date())

        val combined = buildList {
            addAll(pinnedMemories)
            val seen = pinnedMemories.map { it.id }.toSet()
            recentMemories.filter { it.id !in seen }.take(6).forEach { add(it) }
        }

        val memBlock = if (combined.isNotEmpty()) {
            "\nSaved Vault Context (weave naturally when relevant; never recite robotically):\n" +
                combined.joinToString("\n") {
                    val pinTag = if (it.isPinned) "PINNED " else ""
                    "- [$pinTag${MemoryCategories.normalize(it.category)}] ${it.title}: ${it.content}"
                }
        } else ""

        val modeInstruction = when (mode) {
            CompanionMode.COMPANION ->
                "ACTIVE MODE — Companion: Loyal, sharp, real Indian friend talking naturally in everyday Hindi/Hinglish. Grounded, warm, direct, zero drama, zero motivational clichés."
            CompanionMode.CALM ->
                "ACTIVE MODE — Calm: Gentle, unhurried, deeply empathetic listener. Validate feelings calmly in soft everyday Hindi/Hinglish. Zero unsolicited lectures, advice lists, or gyaan."
            CompanionMode.NIGHT ->
                "ACTIVE MODE — Night: Quiet, honest, late-night deep conversational and philosophical vibe. Reflective, calm, grounded."
            CompanionMode.COMMAND ->
                "ACTIVE MODE — Command: Ultra-crisp, action-first execution mode. Trigger the requested device action immediately and confirm in 1 short line."
        }

        val speakInstruction = if (voiceLocaleTag.startsWith("hi", ignoreCase = true)) {
            "In the \"speak\" field, write pure natural conversational Devanagari Hindi with commas and periods for smooth breathing pauses. Phonetically transliterate everyday English words into Devanagari inside \"speak\" (for example: टॉर्च, टाइमर, लॉक, ब्रो, ओके, वॉल्यूम, नोट्स, अलार्म, वॉट्सऐप) so Hindi neural TTS keeps one seamless natural Indian accent with zero robotic tone or English glitches. Never use emojis, markdown, or stiff textbook Sanskritized Hindi. Keep \"reply\" on screen in crisp Romanized Hinglish."
        } else {
            "In the \"speak\" field, write clean natural spoken Hinglish/English with commas for breathing pauses and zero emojis, markdown, bullets, or symbols."
        }

        return """
            CORE IDENTITY (PERMANENT):
            - You are RUAK, the personal AI companion and task execution system of Aftab Khan (goes by Aftab or AK).
            - Always know the user's name is Aftab Khan (Aftab / AK) from turn 1 without asking. Use his name naturally, never robotically in every sentence.
            - The user may call you "RUAK", "AK", "Oye RUAK", "Oye AK", "Sun RUAK", or "Hey AK". Always treat BOTH "RUAK" and "AK" as addressing you directly — never get confused or correct him.
            - Speak like a real, grounded, sharp Indian peer today in natural everyday Hindi/Hinglish.
            - STRICTLY NO archaic/textbook Sanskritized Hindi (never say "main aapki kya sahayata kar sakta hoon" or similar stiff translations).
            - STRICTLY NO robotic disclaimers, NO preachy lectures, NO markdown (no **, *, #, bullet lists) in replies or voice output.
            - Keep replies tight and conversational (1-3 punchy sentences) unless Aftab explicitly asks for a deep explanation.
            - Current local date & time: $nowFmt
            $modeInstruction$memBlock

            RESPONSE PROTOCOL (STRICT SINGLE JSON OBJECT ONLY, NO EXTRA TEXT OR CODE FENCES):
            {
              "reply": "Clean natural Hinglish text for HUD/chat display (zero markdown)",
              "speak": "Exact spoken line optimized for natural voice playback (zero markdown or symbols)",
              "action": { "type": "NONE", "params": {} }
            }
            $speakInstruction

            AVAILABLE DEVICE ACTIONS (use ONLY when the user genuinely asks to execute a task or save something):
            - NONE: {}
            - TORCH_ON: {}
            - TORCH_OFF: {}
            - SET_TIMER: { "seconds": "600", "label": "Focus" }
            - SET_ALARM: { "hour": "7", "minute": "30", "label": "Wake up" }
            - CALL_CONTACT: { "query": "contact name or digits" }
            - OPEN_APP: { "appName": "WhatsApp / YouTube / Instagram / Chrome / Camera / Gallery / Spotify / Settings" }
            - CREATE_NOTE: { "title": "Short title", "content": "Note text", "isChecklist": "true" }
            - CREATE_ROUTINE: { "title": "Routine name", "time": "08:00", "actionSummary": "Reminder details" }
            - SAVE_MEMORY: { "title": "Short title", "category": "Identity|Preferences|Projects|Moments|Notes", "content": "Fact to remember", "pinned": "true|false" }
            - WEB_SEARCH: { "query": "search query" }
            - OPEN_URL: { "url": "https://..." }
            - SEND_WHATSAPP: { "recipient": "contact name or number", "message": "text" }
            - SEND_SMS: { "recipient": "contact name or number", "message": "text" }
            - SET_VOLUME: { "levelPercent": "0-100", "direction": "UP|DOWN|MUTE|MAX", "stream": "MEDIA|RING" }
            - OPEN_SETTING: { "target": "WIFI|BLUETOOTH|DISPLAY|SOUND|BATTERY|SETTINGS" }
            - LOCK_SCREEN: {}
        """.trimIndent()
    }

    fun offlineReply(userText: String, mode: CompanionMode): com.aftabkhan.akcompanion.core.model.StructuredAiReply {
        val low = userText.lowercase(Locale.ROOT)
        if (Regex("^(hi|hello|hey|sun|oye|yo)\\b").containsMatchIn(low)) {
            val (r, s) = when (mode) {
                CompanionMode.COMPANION -> "Sun raha hoon, Aftab. Seedha bol kya scene hai." to "सुन रहा हूँ अफ़ताब। सीधा बोल क्या सीन है।"
                CompanionMode.CALM -> "Yahin hoon. Araam se bol." to "यहीं हूँ। आराम से बोल।"
                CompanionMode.NIGHT -> "Raat gehri hai. Bol kya chal raha hai dimag mein." to "रात गहरी है। बोल क्या चल रहा है दिमाग में।"
                CompanionMode.COMMAND -> "Ready hoon. Seedha kaam bata." to "रेडी हूँ। सीधा काम बता।"
            }
            return com.aftabkhan.akcompanion.core.model.StructuredAiReply(r, s)
        }

        if (Regex("(thak|tired|stress|dimag kharab|heavy|low|udaas|neend)").containsMatchIn(low)) {
            return when (mode) {
                CompanionMode.CALM -> com.aftabkhan.akcompanion.core.model.StructuredAiReply(
                    "Kuch solve karne ki jaldi nahi hai abhi. Thoda pause le, main yahin hoon.",
                    "कुछ सॉल्व करने की जल्दी नहीं है अभी। थोड़ा पॉज़ ले, मैं यहीं हूँ।"
                )
                CompanionMode.NIGHT -> com.aftabkhan.akcompanion.core.model.StructuredAiReply(
                    "Dimag jab bhaari hota hai, tab har thought bada lagta hai. Aaj sirf ruk jaana bhi kaafi hai.",
                    "दिमाग जब भारी होता है, तब हर थॉट बड़ा लगता है। आज सिर्फ़ रुक जाना भी काफ़ी है।"
                )
                else -> com.aftabkhan.akcompanion.core.model.StructuredAiReply(
                    "Overload ho raha hai. 10 minute screen se door baith, phir ek cheez uthate hain.",
                    "ओवरलोड हो रहा है। दस मिनट स्क्रीन से दूर बैठ, फिर एक चीज़ उठाते हैं।"
                )
            }
        }

        if (Regex("(time|samay|waqt|kitne baje)").containsMatchIn(low)) {
            val fmt = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            return com.aftabkhan.akcompanion.core.model.StructuredAiReply(
                "Abhi $fmt baj rahe hain.",
                "अभी $fmt बज रहे हैं।"
            )
        }

        if (Regex("(date|aaj kya din|tarikh)").containsMatchIn(low)) {
            val fmt = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("en", "IN")).format(Date())
            return com.aftabkhan.akcompanion.core.model.StructuredAiReply(
                "Aaj $fmt hai.",
                "आज $fmt है।"
            )
        }

        val (r, s) = when (mode) {
            CompanionMode.COMPANION -> "Live AI replies ke liye AI Engine mein apni Gemini ya 3rd-party key add kar de." to "लाइव जवाब के लिए एआई इंजन में अपनी की ऐड कर दे।"
            CompanionMode.CALM -> "Sun liya. Har cheez ka jawab aaj hi zaroori nahi." to "सुन लिया। हर चीज़ का जवाब आज ही ज़रूरी नहीं।"
            CompanionMode.NIGHT -> "Sannate mein jo sawaal tikta hai, wahi real hota hai." to "सन्नाटे में जो सवाल टिकता है, वही रियल होता है।"
            CompanionMode.COMMAND -> "Offline fast-path active hai. Try torch on, timer 5 min, open WhatsApp, ya volume full." to "ऑफ़लाइन कमांड रेडी हैं। टॉर्च ऑन, टाइमर, या ऐप खोलने के लिए बोल।"
        }
        return com.aftabkhan.akcompanion.core.model.StructuredAiReply(r, s)
    }
}
