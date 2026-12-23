package com.aftabkhan.akcompanion.core.ai

import com.aftabkhan.akcompanion.core.model.AiAction
import com.aftabkhan.akcompanion.core.model.StructuredAiReply
import org.json.JSONObject

object AiResponseParser {

    fun parse(rawOutput: String): StructuredAiReply {
        val cleaned = rawOutput
            .trim()
            .replace(Regex("^```(?:json)?\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*```$"), "")
            .trim()

        val jsonCandidate = extractJsonObject(cleaned)
        if (jsonCandidate != null) {
            val parsed = runCatching {
                val obj = JSONObject(jsonCandidate)
                val reply = stripMarkdown(obj.optString("reply").trim())
                val speak = stripMarkdown(obj.optString("speak").trim())
                val actionObj = obj.optJSONObject("action")
                val actionType = actionObj?.optString("type")?.trim()?.uppercase().orEmpty().ifBlank { "NONE" }
                val paramsMap = mutableMapOf<String, String>()
                val paramsObj = actionObj?.optJSONObject("params")
                if (paramsObj != null) {
                    val keys = paramsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = paramsObj.opt(k)
                        if (v != null && v != JSONObject.NULL) {
                            paramsMap[k] = v.toString().trim()
                        }
                    }
                }
                val finalReply = reply.ifBlank { speak }
                val finalSpeak = speak.ifBlank { finalReply }
                if (finalReply.isBlank()) null
                else StructuredAiReply(
                    reply = finalReply,
                    speak = finalSpeak,
                    action = AiAction(type = actionType, params = paramsMap)
                )
            }.getOrNull()

            if (parsed != null) return parsed
        }

        val fallback = stripMarkdown(cleaned).ifBlank { "Samajh nahi aaya, ek baar phir bol." }
        return StructuredAiReply(
            reply = fallback,
            speak = fallback,
            action = AiAction("NONE")
        )
    }

    fun stripMarkdown(input: String): String {
        return input
            .replace(Regex("```[\\s\\S]*?```"), " ")
            .replace(Regex("\\*\\*|__|~~|`"), "")
            .replace(Regex("(?m)^\\s*#+\\s*"), "")
            .replace(Regex("(?m)^\\s*[-*•]+\\s+"), "")
            .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
    }

    fun stripForSpeech(input: String): String {
        return stripMarkdown(input)
            .replace(Regex("https?://\\S+"), "")
            .replace(Regex("[\\x{1F300}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{FE00}-\\x{FE0F}\\x{200D}]"), "")
            .replace(Regex("[*_~#`<>|\\[\\]{}]"), "")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
    }

    private fun extractJsonObject(text: String): String? {
        if (text.startsWith("{") && text.endsWith("}")) return text
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1)
        }
        return null
    }
}
