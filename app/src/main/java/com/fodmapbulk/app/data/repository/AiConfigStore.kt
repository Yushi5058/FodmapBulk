package com.fodmapbulk.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.fodmapbulk.app.BuildConfig
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.data.remote.AiProvider
import com.fodmapbulk.app.data.remote.GrokConfig
import com.fodmapbulk.app.data.remote.defaultAiBaseUrl
import com.fodmapbulk.app.data.remote.normalizeAiBaseUrl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local-only runtime configuration for the AI coach.
 *
 * SharedPreferences is the source of truth in the app. A nullable context keeps the store
 * constructible in plain JVM tests; in that case values live in memory only.
 */
class AiConfigStore(context: Context? = null) {
    private val prefs: SharedPreferences? = runCatching {
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }.getOrNull()

    private var fallbackProvider: String? = null
    private var fallbackApiKey: String? = null
    private var fallbackModel: String? = null
    private var fallbackBaseUrl: String? = null
    private var fallbackEnabled: Boolean? = null

    private val _status = MutableStateFlow(configurationStatus())
    val status: StateFlow<String> = _status.asStateFlow()

    val provider: AiProvider
        get() = AiProvider.fromRaw(
            stringValue(KEY_PROVIDER, fallbackProvider, DEFAULT_PROVIDER_RAW)
        )

    val apiKey: String
        get() = stringValue(KEY_API_KEY, fallbackApiKey, DEFAULT_API_KEY).trim()

    val model: String
        get() {
            val raw = stringValue(KEY_MODEL, fallbackModel, DEFAULT_MODEL).trim()
            return when {
                raw.isBlank() -> providerDefaultModel(provider)
                provider == AiProvider.OLLAMA && raw.startsWith("grok", ignoreCase = true) ->
                    OLLAMA_MODEL
                provider == AiProvider.XAI && raw.startsWith("gpt-oss", ignoreCase = true) ->
                    XAI_MODEL
                else -> raw
            }
        }

    val baseUrl: String
        get() {
            val raw = stringValue(KEY_BASE_URL, fallbackBaseUrl, DEFAULT_BASE_URL)
            return when {
                provider == AiProvider.XAI && raw.contains("11434") -> defaultAiBaseUrl(AiProvider.XAI)
                provider == AiProvider.OLLAMA && raw.contains("api.x.ai") ->
                    defaultAiBaseUrl(AiProvider.OLLAMA)
                else -> normalizeAiBaseUrl(raw, provider)
            }
        }

    val enabled: Boolean
        get() = if (prefs?.contains(KEY_ENABLED) == true) {
            prefs.getBoolean(KEY_ENABLED, DEFAULT_ENABLED)
        } else {
            fallbackEnabled ?: DEFAULT_ENABLED
        }

    fun config(): GrokConfig = GrokConfig(
        provider = provider,
        apiKey = apiKey,
        model = model,
        baseUrl = baseUrl,
        enabled = enabled
    )

    /** Cloud is used only when fully configured; otherwise AssistantBrain stays local. */
    fun isCloudReady(): Boolean {
        val current = config()
        return current.enabled &&
            current.baseUrl.isNotBlank() &&
            (current.provider != AiProvider.XAI || current.apiKey.isNotBlank())
    }

    fun providerLabel(): String = provider.label

    fun applySettings(
        provider: AiProvider,
        baseUrl: String,
        model: String,
        apiKey: String,
        enabled: Boolean
    ) {
        writeString(KEY_PROVIDER, provider.name.lowercase())
        writeString(KEY_BASE_URL, baseUrl.trim())
        writeString(KEY_MODEL, model.trim())
        writeString(KEY_API_KEY, apiKey.trim())
        prefs?.edit()?.putBoolean(KEY_ENABLED, enabled)?.apply()
            ?: run { fallbackEnabled = enabled }
        refreshStatus()
    }

    fun setApiKey(key: String?) {
        writeString(KEY_API_KEY, key?.trim().orEmpty())
        refreshStatus()
    }

    fun setModel(value: String?) {
        writeString(KEY_MODEL, value?.trim().orEmpty())
        refreshStatus()
    }

    fun setBaseUrl(value: String?) {
        writeString(KEY_BASE_URL, value.orEmpty())
        refreshStatus()
    }

    fun setEnabled(value: Boolean) {
        prefs?.edit()?.putBoolean(KEY_ENABLED, value)?.apply()
            ?: run { fallbackEnabled = value }
        refreshStatus()
    }

    /** Human-readable status that never includes the credential itself. */
    fun configurationStatus(): String {
        val current = config()
        val label = current.provider.label
        return when {
            !current.enabled -> "Offline coach · $label disabled"
            current.provider == AiProvider.XAI && current.apiKey.isBlank() ->
                "Offline coach · no Grok key"
            current.baseUrl.isBlank() -> "Offline coach · no $label endpoint"
            else -> "$label · ${current.model}"
        }
    }

    fun refreshStatus() {
        _status.value = configurationStatus()
    }

    private fun stringValue(key: String, fallback: String?, default: String): String =
        if (prefs?.contains(key) == true) {
            prefs.getString(key, "").orEmpty()
        } else {
            fallback ?: default
        }

    private fun writeString(key: String, value: String) {
        prefs?.edit()?.putString(key, value)?.apply()
        if (prefs == null) {
            when (key) {
                KEY_PROVIDER -> fallbackProvider = value
                KEY_API_KEY -> fallbackApiKey = value
                KEY_MODEL -> fallbackModel = value
                KEY_BASE_URL -> fallbackBaseUrl = value
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "fodmapbulk_grok_config"
        private const val KEY_PROVIDER = "ai_provider"
        private const val KEY_API_KEY = "grok_api_key"
        private const val KEY_MODEL = "grok_model"
        private const val KEY_BASE_URL = "grok_base_url"
        private const val KEY_ENABLED = "grok_enabled"

        private const val OLLAMA_MODEL = "gpt-oss:20b"
        private const val XAI_MODEL = "grok-4.7"

        val DEFAULT_PROVIDER_RAW: String = BuildConfig.AI_PROVIDER.trim().ifBlank { "ollama" }
        val DEFAULT_MODEL: String = BuildConfig.AI_MODEL.trim().ifBlank { OLLAMA_MODEL }
        val DEFAULT_BASE_URL: String = BuildConfig.AI_BASE_URL.trim()
        val DEFAULT_API_KEY: String = BuildConfig.AI_API_KEY.trim()
        val DEFAULT_ENABLED: Boolean = BuildConfig.AI_ENABLED

        fun providerDefaultModel(provider: AiProvider): String = when (provider) {
            AiProvider.OLLAMA -> OLLAMA_MODEL
            AiProvider.XAI -> XAI_MODEL
            AiProvider.CUSTOM -> DEFAULT_MODEL.ifBlank { OLLAMA_MODEL }
        }

        fun providerDefaultBaseUrl(provider: AiProvider): String =
            if (provider == AiProvider.XAI && DEFAULT_BASE_URL.contains("11434")) {
                defaultAiBaseUrl(provider)
            } else if (provider == AiProvider.OLLAMA && DEFAULT_BASE_URL.contains("api.x.ai")) {
                defaultAiBaseUrl(provider)
            } else {
                normalizeAiBaseUrl(DEFAULT_BASE_URL, provider)
            }

        fun fromCurrentApp(): AiConfigStore = runCatching {
            AiConfigStore(FodmapBulkApp.instance.applicationContext)
        }.getOrElse { AiConfigStore(null) }
    }
}
