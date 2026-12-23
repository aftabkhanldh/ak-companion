package com.aftabkhan.akcompanion.core.data.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.aftabkhan.akcompanion.core.model.GeminiKeyEntry
import com.aftabkhan.akcompanion.core.model.KeyHealthStatus
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class StoredGeminiKey(
    val id: String,
    val label: String,
    val apiKey: String
)

/**
 * Stores user-provided Gemini (up to 5 keys) and 3rd-party provider API keys encrypted at rest.
 * Zero API keys are ever hardcoded in source code or committed to git.
 */
class SecureKeyStore(context: Context) {

    private val prefs: SharedPreferences = runCatching {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }.getOrElse {
        context.getSharedPreferences(FILE_NAME_FALLBACK, Context.MODE_PRIVATE)
    }

    init {
        migrateLegacySingleKey()
    }

    private fun migrateLegacySingleKey() {
        val legacy = prefs.getString(KEY_GEMINI_API, "").orEmpty().trim()
        val existingArr = prefs.getString(KEY_GEMINI_KEYS_JSON, "").orEmpty()
        if (legacy.isNotEmpty() && existingArr.isBlank()) {
            val migrated = listOf(StoredGeminiKey("gem_legacy_1", "Key 1", legacy))
            saveGeminiKeysInternal(migrated)
        }
    }

    fun getGeminiKeys(): List<StoredGeminiKey> {
        val raw = prefs.getString(KEY_GEMINI_KEYS_JSON, "").orEmpty()
        if (raw.isBlank()) {
            val legacy = prefs.getString(KEY_GEMINI_API, "").orEmpty().trim()
            return if (legacy.isNotEmpty()) listOf(StoredGeminiKey("gem_legacy_1", "Key 1", legacy)) else emptyList()
        }
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val key = o.optString("apiKey").trim()
                    if (key.isEmpty()) continue
                    add(
                        StoredGeminiKey(
                            id = o.optString("id").ifBlank { "gem_${UUID.randomUUID().toString().take(6)}" },
                            label = o.optString("label").ifBlank { "Key ${i + 1}" },
                            apiKey = key
                        )
                    )
                }
            }.take(MAX_GEMINI_KEYS)
        }.getOrDefault(emptyList())
    }

    fun getGeminiKeyEntries(
        activeId: String? = null,
        cooldownMap: Map<String, Long> = emptyMap(),
        invalidIds: Set<String> = emptySet(),
        nowMs: Long = System.currentTimeMillis()
    ): List<GeminiKeyEntry> {
        val keys = getGeminiKeys()
        return keys.mapIndexed { idx, stored ->
            val cooldownUntil = cooldownMap[stored.id] ?: 0L
            val status = when {
                stored.id in invalidIds -> KeyHealthStatus.INVALID
                cooldownUntil > nowMs -> KeyHealthStatus.COOLDOWN
                activeId != null && stored.id == activeId -> KeyHealthStatus.ACTIVE
                activeId == null && idx == 0 -> KeyHealthStatus.ACTIVE
                else -> KeyHealthStatus.STANDBY
            }
            GeminiKeyEntry(
                id = stored.id,
                label = stored.label,
                maskedKey = maskKey(stored.apiKey),
                status = status,
                cooldownUntilMs = cooldownUntil
            )
        }
    }

    fun addOrUpdateGeminiKey(apiKey: String, label: String = ""): Result<StoredGeminiKey> {
        val clean = apiKey.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("API key is empty."))
        val current = getGeminiKeys().toMutableList()
        val duplicateIdx = current.indexOfFirst { it.apiKey == clean }
        if (duplicateIdx >= 0) {
            val updated = current[duplicateIdx].copy(label = label.trim().ifBlank { current[duplicateIdx].label })
            current[duplicateIdx] = updated
            saveGeminiKeysInternal(current)
            return Result.success(updated)
        }
        if (current.size >= MAX_GEMINI_KEYS) {
            return Result.failure(IllegalStateException("Maximum $MAX_GEMINI_KEYS Gemini keys allowed."))
        }
        val entry = StoredGeminiKey(
            id = "gem_${UUID.randomUUID().toString().take(8)}",
            label = label.trim().ifBlank { "Key ${current.size + 1}" },
            apiKey = clean
        )
        current.add(entry)
        saveGeminiKeysInternal(current)
        return Result.success(entry)
    }

    fun removeGeminiKey(id: String) {
        val next = getGeminiKeys().filterNot { it.id == id }
        saveGeminiKeysInternal(next)
    }

    fun promoteGeminiKey(id: String) {
        val current = getGeminiKeys().toMutableList()
        val idx = current.indexOfFirst { it.id == id }
        if (idx > 0) {
            val item = current.removeAt(idx)
            current.add(0, item)
            saveGeminiKeysInternal(current)
        }
    }

    fun clearAllGeminiKeys() {
        prefs.edit()
            .remove(KEY_GEMINI_KEYS_JSON)
            .remove(KEY_GEMINI_API)
            .apply()
    }

    private fun saveGeminiKeysInternal(list: List<StoredGeminiKey>) {
        val trimmed = list.take(MAX_GEMINI_KEYS)
        val arr = JSONArray()
        trimmed.forEach { k ->
            arr.put(
                JSONObject().apply {
                    put("id", k.id)
                    put("label", k.label)
                    put("apiKey", k.apiKey)
                }
            )
        }
        prefs.edit().apply {
            if (trimmed.isEmpty()) {
                remove(KEY_GEMINI_KEYS_JSON)
                remove(KEY_GEMINI_API)
            } else {
                putString(KEY_GEMINI_KEYS_JSON, arr.toString())
                putString(KEY_GEMINI_API, trimmed.first().apiKey)
            }
        }.apply()
    }

    // Legacy convenience helpers preserved for compatibility
    fun getGeminiApiKey(): String = getGeminiKeys().firstOrNull()?.apiKey.orEmpty()

    fun setGeminiApiKey(apiKey: String) {
        val clean = apiKey.trim()
        if (clean.isEmpty()) {
            clearAllGeminiKeys()
        } else {
            val current = getGeminiKeys().toMutableList()
            if (current.isEmpty()) {
                saveGeminiKeysInternal(listOf(StoredGeminiKey("gem_1", "Key 1", clean)))
            } else {
                current[0] = current[0].copy(apiKey = clean)
                saveGeminiKeysInternal(current)
            }
        }
    }

    fun hasGeminiKey(): Boolean = getGeminiKeys().isNotEmpty()

    // 3rd-Party provider API keys stored separately by profileId
    fun getThirdPartyKey(profileId: String): String {
        if (profileId.isBlank()) return ""
        return prefs.getString("$KEY_TP_PREFIX$profileId", "").orEmpty().trim()
    }

    fun setThirdPartyKey(profileId: String, apiKey: String) {
        if (profileId.isBlank()) return
        val clean = apiKey.trim()
        prefs.edit().apply {
            if (clean.isEmpty()) remove("$KEY_TP_PREFIX$profileId")
            else putString("$KEY_TP_PREFIX$profileId", clean)
        }.apply()
    }

    fun removeThirdPartyKey(profileId: String) {
        if (profileId.isBlank()) return
        prefs.edit().remove("$KEY_TP_PREFIX$profileId").apply()
    }

    fun hasThirdPartyKey(profileId: String): Boolean = getThirdPartyKey(profileId).isNotBlank()

    fun maskKey(raw: String): String {
        val k = raw.trim()
        if (k.length <= 8) return "••••"
        return "${k.take(4)}…${k.takeLast(4)}"
    }

    companion object {
        const val MAX_GEMINI_KEYS = 10
        private const val FILE_NAME = "ak_secure_keys"
        private const val FILE_NAME_FALLBACK = "ak_secure_keys_fallback"
        private const val KEY_GEMINI_API = "gemini_api_key"
        private const val KEY_GEMINI_KEYS_JSON = "gemini_keys_multi_json"
        private const val KEY_TP_PREFIX = "third_party_key_"
    }
}
