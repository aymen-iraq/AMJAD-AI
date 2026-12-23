package com.amjad.ai.core.database

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.amjad.ai.core.common.AppLanguage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "amjad_settings")

@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_tag")
        val PROVIDER = stringPreferencesKey("ai_provider")
        val MODEL_NAME = stringPreferencesKey("ai_model_name")
        val BACKEND_PROXY_URL = stringPreferencesKey("backend_proxy_url")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val CONFIRM_SENSITIVE = booleanPreferencesKey("confirm_sensitive_actions")
    }

    val language: Flow<AppLanguage> = context.dataStore.data.map {
        AppLanguage.fromTag(it[Keys.LANGUAGE] ?: AppLanguage.ENGLISH.tag)
    }

    val selectedProvider: Flow<String> = context.dataStore.data.map {
        it[Keys.PROVIDER] ?: "local"
    }

    val modelName: Flow<String> = context.dataStore.data.map {
        it[Keys.MODEL_NAME] ?: "gemini-2.5-flash"
    }

    val backendProxyUrl: Flow<String> = context.dataStore.data.map {
        it[Keys.BACKEND_PROXY_URL] ?: ""
    }

    val ttsEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.TTS_ENABLED] ?: true
    }

    val confirmSensitive: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.CONFIRM_SENSITIVE] ?: true
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.tag }
    }

    suspend fun setProvider(provider: String) {
        context.dataStore.edit { it[Keys.PROVIDER] = provider }
    }

    suspend fun setModelName(model: String) {
        context.dataStore.edit { it[Keys.MODEL_NAME] = model }
    }

    suspend fun setBackendProxyUrl(url: String) {
        context.dataStore.edit { it[Keys.BACKEND_PROXY_URL] = url.trim() }
    }

    suspend fun setTtsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TTS_ENABLED] = enabled }
    }

    suspend fun setConfirmSensitive(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CONFIRM_SENSITIVE] = enabled }
    }
}
