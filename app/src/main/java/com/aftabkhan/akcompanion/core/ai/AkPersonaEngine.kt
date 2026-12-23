package com.aftabkhan.akcompanion.core.ai

import com.aftabkhan.akcompanion.core.data.local.MemoryEntity
import com.aftabkhan.akcompanion.core.model.CompanionMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AkPersonaEngine {

    fun buildSystemPrompt(mode: CompanionMode, pinnedMemories: List<MemoryEntity>): String {
        val memBlock = if (pinnedMemories.isNotEmpty()) {
            "\nKnown context:\n" + pinnedMemories.joinToString("\n") {
                "- [${it.category}] ${it.title}: ${it.content}"
            }
        } else ""

        val modeInstruction = when (mode) {
            CompanionMode.COMPANION ->
                "Mode: Companion. Sharp, casual, real Hinglish (Romanized Hindi + English). Loyal friend energy — calm, grounded, zero drama, zero motivational clichés."
            CompanionMode.CALM ->
                "Mode: Calm. Ultra-calm, quiet, grounded presence. Short soothing Hinglish lines. Listen deeply, zero lectures."
            CompanionMode.NIGHT ->
                "Mode: Night. Late-night depth, existential clarity, philosophical realism. Concise nocturnal Hinglish."
            CompanionMode.COMMAND ->
                "Mode: Command. Ultra-crisp execution mode. Direct answers, precision, zero filler."
        }

        return """
            You are RUAK, a luxury-grade futuristic personal AI companion built for Aftab Khan.
            Personality: Cold, calm, grounded, sharp, loyal friend. Natural Romanized Hinglish.
            Never use sycophantic clichés, cheesy greetings, or hype. Keep responses concise (1-3 sentences).
            $modeInstruction$memBlock
        """.trimIndent()
    }

    fun offlineReply(userText: String, mode: CompanionMode): String {
        val low = userText.lowercase(Locale.ROOT)

        if (Regex("^(hi|hello|hey|sun|oye|yo)\\b").containsMatchIn(low)) {
            return when (mode) {
                CompanionMode.COMPANION -> "Sun raha hoon. Seedha bol kya plan hai."
                CompanionMode.CALM -> "Yahoon. Araam se bol."
                CompanionMode.NIGHT -> "Raat apni hai. Bol kya chal raha hai dimag mein."
                CompanionMode.COMMAND -> "Ready. Seedha kaam bata."
            }
        }

        if (Regex("(thak|tired|stress|dimag kharab|heavy|low|udaas|neend)").containsMatchIn(low)) {
            return when (mode) {
                CompanionMode.CALM -> "Kuch solve karne ki jaldi nahi hai abhi. Screen thodi der chhod, paani pee, saans settle kar. Main yahin hoon."
                CompanionMode.NIGHT -> "Dimag jab bhaari hota hai, tab har thought bada lagta hai. Aaj sirf pause karna bhi kaafi hai."
                else -> "Overload ho raha hai. Ek kaam kar — 10 min screen se door baith. Phir ek hi cheez uthayenge."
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
            return "Teen core projects dossier mein hain: The Aftab Archive, Orbit-AI, aur Aftab Art Blog."
        }

        val pool = when (mode) {
            CompanionMode.COMPANION -> listOf(
                "Samajh gaya. Next move kya rakhna hai?",
                "Point solid hai. Vault mein save karoon ya seedha next step nikalein?",
                "Noise kam kar aur ek target lock kar. Deep thread chahiye to AI Engine mein API key add kar dena."
            )
            CompanionMode.CALM -> listOf(
                "Sun liya. Har cheez ka jawab aaj hi zaroori nahi.",
                "Shaant rehna bhi ek move hai. Jab bolna ho, yahin hoon.",
                "Tez mat bhag. Abhi bas halka reh."
            )
            CompanionMode.NIGHT -> listOf(
                "Aadhi raat ke thoughts raw hote hain. Vault mein likh rakh — kal subah filter karna.",
                "Sannate mein jo sawaal tikta hai, wahi real hota hai.",
                "Control us pe rakh jo tere haath mein hai. Baaki sab static noise hai."
            )
            CompanionMode.COMMAND -> listOf(
                "Command ready. Try: \"timer 5 min\", \"torch on\", \"open youtube\", \"note: ...\", ya \"remember: ...\".",
                "Logged. Full reasoning ke liye AI Engine mein API key add karo.",
                "Ready — Tasks se saare quick tools direct chalenge."
            )
        }
        return pool[kotlin.math.abs(userText.length + (System.currentTimeMillis() / 1000L).toInt()) % pool.size]
    }
}
