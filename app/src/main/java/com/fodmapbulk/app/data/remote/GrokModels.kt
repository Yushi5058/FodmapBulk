package com.fodmapbulk.app.data.remote

import com.squareup.moshi.Json

/** Cloud coach backend. Ollama is free/local; xAI is paid; custom is any OpenAI-compatible API. */
enum class AiProvider(val label: String) {
    OLLAMA("Ollama"),
    XAI("Grok"),
    CUSTOM("AI");

    companion object {
        fun fromRaw(raw: String?): AiProvider = when (raw?.trim()?.lowercase()) {
            "xai", "grok", "api.x.ai" -> XAI
            "custom", "openai", "proxy" -> CUSTOM
            else -> OLLAMA
        }
    }
}

data class GrokConfig(
    val provider: AiProvider,
    val apiKey: String,
    val model: String,
    val baseUrl: String,
    val enabled: Boolean
)

fun defaultAiBaseUrl(provider: AiProvider): String = when (provider) {
    AiProvider.OLLAMA -> "http://localhost:11434/v1/"
    AiProvider.XAI -> "https://api.x.ai/v1/"
    AiProvider.CUSTOM -> ""
}

fun normalizeAiBaseUrl(raw: String, provider: AiProvider): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return defaultAiBaseUrl(provider)
    return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
}

/** Backward-compatible helper for callers that only know the old xAI default. */
fun normalizeGrokBaseUrl(raw: String): String = normalizeAiBaseUrl(raw, AiProvider.XAI)

data class GrokRequest(
    val model: String,
    val instructions: String,
    val input: String,
    val temperature: Double = 0.2,
    @Json(name = "max_output_tokens")
    val maxOutputTokens: Int = 700,
    val store: Boolean = false,
    val text: GrokTextRequest = GrokTextRequest()
)

data class GrokTextRequest(
    val format: GrokFormatRequest = GrokFormatRequest()
)

data class GrokFormatRequest(
    val type: String = "json_object"
)

data class GrokResponse(
    val output: List<GrokOutputItem>? = null,
    @Json(name = "output_text")
    val outputText: String? = null,
    val error: GrokError? = null
) {
    fun extractText(): String? {
        val fromOutput = output.orEmpty()
            .flatMap { it.content.orEmpty() }
            .filter { it.type.equals("output_text", ignoreCase = true) }
            .mapNotNull { it.text?.trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n")

        return fromOutput.takeIf { it.isNotBlank() }
            ?: outputText?.trim()?.takeIf { it.isNotBlank() }
    }
}

data class GrokOutputItem(
    val content: List<GrokContentItem>? = null
)

data class GrokContentItem(
    val type: String? = null,
    val text: String? = null
)

data class ChatCompletionRequest(
    val model: String,
    val messages: List<ApiChatMessage>,
    val temperature: Double = 0.2,
    @Json(name = "max_tokens")
    val maxTokens: Int = 700,
    @Json(name = "response_format")
    val responseFormat: ChatResponseFormat = ChatResponseFormat()
)

data class ChatResponseFormat(
    val type: String = "json_object"
)

data class ApiChatMessage(
    val role: String,
    val content: String
)

data class ChatCompletionResponse(
    val choices: List<ChatChoice>? = null,
    val error: GrokError? = null
) {
    fun extractText(): String? =
        choices?.firstOrNull()?.message?.content?.trim()?.takeIf { it.isNotBlank() }
}

data class ChatChoice(
    val message: ApiChatMessage? = null
)

data class GrokError(
    val message: String? = null,
    val code: String? = null,
    val type: String? = null
)
