package com.amjad.ai.core.network

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Stores user-entered optional API credentials encrypted via Android Keystore.
 * No API keys are ever hardcoded into the APK.
 */
@Singleton
class SecureKeyStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences? = runCatching {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "amjad_secure_keys",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }.getOrNull()

    fun isSecureStorageAvailable(): Boolean = prefs != null

    fun getGeminiApiKey(): String = prefs?.getString(KEY_GEMINI, "").orEmpty()

    fun setGeminiApiKey(key: String) {
        checkNotNull(prefs) { "Encrypted credential storage is unavailable on this device. The key was not saved." }
            .edit().putString(KEY_GEMINI, key.trim()).apply()
    }

    fun clearGeminiApiKey() {
        prefs?.edit()?.remove(KEY_GEMINI)?.apply()
    }

    companion object {
        private const val KEY_GEMINI = "gemini_api_key"
    }
}
