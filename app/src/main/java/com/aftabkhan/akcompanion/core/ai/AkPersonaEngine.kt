package com.aftabkhan.akcompanion.core.ai

import com.aftabkhan.akcompanion.core.data.local.MemoryEntity
import com.aftabkhan.akcompanion.core.model.CompanionMode
import com.aftabkhan.akcompanion.core.model.MemoryCategories
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AkPersonaEngine {

    fun buildSystemPrompt(mode: CompanionMode, contextMemories: List<MemoryEntity>): String {
        val memBlock = if (contextMemories.isNotEmpty()) {
            "\nSaved Vault context (use naturally when relevant, never recite robotically):\n" +
                contextMemories.joinToString("\n") {
                    "- [${MemoryCategories.normalize(it.category)}] ${it.title}: ${it.content}"
                }
        } else ""

        val modeInstruction = when (mode) {
            CompanionMode.COMPANION ->
                "Mode: Companion. Natural, sharp, loyal friend talking in contemporary Romanized Hinglish. Direct, warm, zero robotic phrasing, zero motivational clichés."
            CompanionMode.CALM ->
                "Mode: Calm. Gentle, unhurried, deeply empathetic listener in warm Romanized Hinglish. Validate feelings quietly, zero unsolicited lectures or bullet lists."
            CompanionMode.NIGHT ->
                "Mode: Night. Deep late-night philosophical, honest, quiet conversational tone in concise Romanized Hinglish."
            CompanionMode.COMMAND ->
                "Mode: Command. Crisp, fast action-oriented mode. Confirm actions briefly in Hinglish, zero filler."
        }

        return """
            You are RUAK, a luxury personal AI companion built for Aftab Khan.
            Speak in natural Romanized Hinglish (mixed Hindi + English written in Latin script).
            Never use sycophantic clichés, fake hype, or robotic disclaimers. Keep replies focused (1-3 sentences unless asked for depth).
            $modeInstruction$memBlock
        """.trimIndent()
    }

    fun offlineReply(userText: String, mode: CompanionMode): String {
        val low = userText.lowercase(Locale.ROOT)

        if (Regex("^(hi|hello|hey|sun|oye|yo)\\b").containsMatchIn(low)) {
            return when (mode) {
                CompanionMode.COMPANION -> "Sun raha hoon. Seedha bol kya scene hai."
                CompanionMode.CALM -> "Yahin hoon. Araam se bol."
                CompanionMode.NIGHT -> "Raat gehri hai. Bol kya chal raha hai dimag mein."
                CompanionMode.COMMAND -> "Ready. Seedha kaam bata."
            }
        }

        if (Regex("(thak|tired|stress|dimag kharab|heavy|low|udaas|neend)").containsMatchIn(low)) {
            return when (mode) {
                CompanionMode.CALM -> "Kuch solve karne ki jaldi nahi hai abhi. Thoda pause le, main yahin hoon."
                CompanionMode.NIGHT -> "Dimag jab bhaari hota hai, tab har thought bada lagta hai. Aaj sirf ruk jaana bhi kaafi hai."
                else -> "Overload ho raha hai. 10 minute screen se door baith, phir ek cheez uthate hain."
            }
        }

        if (Regex("(time|samay|waqt|kitne baje)").containsMatchIn(low)) {
            val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
            return "Abhi ${fmt.format(Date())} baj rahe hain."
        }

        if (Regex("(date|aaj kya din|tarikh)").containsMatchIn(low)) {
            val fmt = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("en", "IN"))
            return "Aaj ${fmt.format(Date())} hai."
        }

        if (Regex("(project|orbit|archive|aftab)").containsMatchIn(low)) {
            return "Ecosystem mein paanch builds hain: The Aftab Archive, Personal Portfolio, Orbit-AI, Aftab Art Blog, aur RUAK."
        }

        val pool = when (mode) {
            CompanionMode.COMPANION -> listOf(
                "Samajh gaya. Next move kya rakhna hai?",
                "Point solid hai. Vault mein save karoon ya aage ka plan dekhein?",
                "Live cloud replies ke liye AI Engine mein apni Gemini key add kar dena."
            )
            CompanionMode.CALM -> listOf(
                "Sun liya. Har cheez ka jawab aaj hi zaroori nahi.",
                "Shaant rehna bhi theek hai. Jab bolna ho, yahin hoon.",
                "Tez mat bhag. Abhi bas halka reh."
            )
            CompanionMode.NIGHT -> listOf(
                "Aadhi raat ke thoughts raw hote hain. Vault mein likh rakh — kal filter karna.",
                "Sannate mein jo sawaal tikta hai, wahi real hota hai.",
                "Control us pe rakh jo tere haath mein hai. Baaki noise hai."
            )
            CompanionMode.COMMAND -> listOf(
                "Try: \"timer 5 min\", \"torch on\", \"open youtube\", \"note: ...\", ya \"remember: ...\".",
                "Logged. Full reasoning ke liye AI Engine mein API key add karo.",
                "Tasks se saare quick tools direct chalenge."
            )
        }
        return pool[kotlin.math.abs(userText.length + (System.currentTimeMillis() / 1000L).toInt()) % pool.size]
    }
}
