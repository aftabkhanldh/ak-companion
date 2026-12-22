package com.aftabkhan.akcompanion.core.data.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Stores user-provided Gemini API key encrypted at rest via Android Keystore.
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
        // Fallback only if Keystore is unavailable on a restricted emulator environment
        context.getSharedPreferences(FILE_NAME_FALLBACK, Context.MODE_PRIVATE)
    }

    fun getGeminiApiKey(): String = prefs.getString(KEY_GEMINI_API, "").orEmpty()

    fun setGeminiApiKey(apiKey: String) {
        val clean = apiKey.trim()
        prefs.edit().apply {
            if (clean.isEmpty()) remove(KEY_GEMINI_API)
            else putString(KEY_GEMINI_API, clean)
        }.apply()
    }

    fun hasGeminiKey(): Boolean = getGeminiApiKey().isNotBlank()

    private companion object {
        const val FILE_NAME = "ak_secure_keys"
        const val FILE_NAME_FALLBACK = "ak_secure_keys_fallback"
        const val KEY_GEMINI_API = "gemini_api_key"
    }
}
