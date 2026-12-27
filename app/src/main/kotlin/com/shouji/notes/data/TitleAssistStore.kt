package com.shouji.notes.data

import android.content.Context
import com.shouji.notes.core.TitleAssist
import com.shouji.notes.core.TitleEngineMode
import com.shouji.notes.core.TitleReasoning

data class TitleAssistSettings(
    val mode: TitleEngineMode = TitleEngineMode.CLOUD_FIRST,
    val baseUrl: String = TitleAssist.DEFAULT_BASE_URL,
    val apiKey: String? = null,
    val model: String = "",
    val reasoning: TitleReasoning = TitleReasoning.NONE,
    val cachedModels: List<String> = emptyList(),
    val cachedModelsBaseUrl: String = "",
) {
    val hasCloudConfig: Boolean
        get() = !apiKey.isNullOrBlank() && model.isNotBlank() && baseUrl.isNotBlank()
}

/** Persistent settings for the local model / cloud API title assistant. */
class TitleAssistStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("shouji_title_assist", Context.MODE_PRIVATE)

    fun load(): TitleAssistSettings {
        val mode = runCatching {
            TitleEngineMode.valueOf(prefs.getString(KEY_MODE, TitleEngineMode.CLOUD_FIRST.name) ?: TitleEngineMode.CLOUD_FIRST.name)
        }.getOrDefault(TitleEngineMode.CLOUD_FIRST)
        val reasoning = runCatching {
            TitleReasoning.valueOf(prefs.getString(KEY_REASONING, TitleReasoning.NONE.name) ?: TitleReasoning.NONE.name)
        }.getOrDefault(TitleReasoning.NONE)
        val base = TitleAssist.normalizeBaseUrl(prefs.getString(KEY_BASE_URL, null) ?: TitleAssist.DEFAULT_BASE_URL)
            ?: TitleAssist.DEFAULT_BASE_URL
        return TitleAssistSettings(
            mode = mode,
            baseUrl = base,
            apiKey = SecretVault.decrypt(prefs.getString(KEY_API_KEY, null)),
            model = prefs.getString(KEY_MODEL, "").orEmpty().trim(),
            reasoning = reasoning,
            cachedModels = prefs.getString(KEY_MODELS, "").orEmpty().split('\n').map { it.trim() }.filter { it.isNotEmpty() },
            cachedModelsBaseUrl = prefs.getString(KEY_MODELS_BASE, "").orEmpty(),
        )
    }

    fun saveMode(mode: TitleEngineMode) {
        prefs.edit().putString(KEY_MODE, mode.name).apply()
    }

    /** Passing a blank [apiKey] keeps the stored key; use [clearApiKey] to remove it. */
    fun saveCloud(baseUrl: String, apiKey: String?, model: String, reasoning: TitleReasoning) {
        val editor = prefs.edit()
            .putString(KEY_BASE_URL, baseUrl)
            .putString(KEY_MODEL, model.trim())
            .putString(KEY_REASONING, reasoning.name)
        if (apiKey != null && apiKey.isNotBlank()) {
            SecretVault.encrypt(apiKey.trim())?.let { editor.putString(KEY_API_KEY, it) }
        }
        editor.apply()
    }

    fun clearApiKey() {
        prefs.edit().remove(KEY_API_KEY).apply()
    }

    fun saveCachedModels(baseUrl: String, models: List<String>) {
        prefs.edit()
            .putString(KEY_MODELS, models.joinToString("\n"))
            .putString(KEY_MODELS_BASE, baseUrl)
            .apply()
    }

    companion object {
        private const val KEY_MODE = "mode"
        private const val KEY_BASE_URL = "cloud_base_url"
        private const val KEY_API_KEY = "cloud_api_key"
        private const val KEY_MODEL = "cloud_model"
        private const val KEY_REASONING = "cloud_reasoning"
        private const val KEY_MODELS = "cloud_models"
        private const val KEY_MODELS_BASE = "cloud_models_base"
    }
}
