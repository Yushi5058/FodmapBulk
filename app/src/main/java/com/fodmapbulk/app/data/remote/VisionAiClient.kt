package com.fodmapbulk.app.data.remote

import com.fodmapbulk.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class VisionConfig(
    val enabled: Boolean,
    val baseUrl: String,
    val model: String,
    val apiKey: String
) {
    val isUsable: Boolean
        get() = enabled && baseUrl.isNotBlank() && model.isNotBlank()

    fun completionsUrl(): String {
        val trimmed = baseUrl.trim().trimEnd('/')
        return if (trimmed.endsWith("/chat/completions")) trimmed else "$trimmed/chat/completions"
    }

    companion object {
        fun fromBuildConfig(): VisionConfig = VisionConfig(
            enabled = BuildConfig.VISION_ENABLED,
            baseUrl = BuildConfig.VISION_BASE_URL,
            model = BuildConfig.VISION_MODEL,
            apiKey = BuildConfig.VISION_API_KEY
        )
    }
}

data class VisionMacros(
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fat: Float
)

data class VisionLabelResult(
    val productName: String?,
    val brand: String?,
    val macros: VisionMacros,
    val confidence: String,
    val rawJson: String
)

data class VisionIngredientResult(
    val productName: String?,
    val ingredientsText: String,
    val aiTriggerWords: List<String>,
    val macros: VisionMacros?,
    val confidence: String,
    val rawJson: String
)

class VisionNotConfiguredException :
    Exception("AI vision is not configured. Set VISION_BASE_URL and VISION_MODEL, then rebuild.")

class VisionRequestException(message: String) : Exception(message)

class VisionAiClient(
    private val config: VisionConfig = VisionConfig.fromBuildConfig(),
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build()
) {
    suspend fun analyzeLabel(imageJpeg: ByteArray): Result<VisionLabelResult> =
        runVision(imageJpeg, LABEL_PROMPT) { VisionResponseParser.parseLabel(it) }

    suspend fun analyzeIngredients(imageJpeg: ByteArray): Result<VisionIngredientResult> =
        runVision(imageJpeg, INGREDIENTS_PROMPT) { VisionResponseParser.parseIngredients(it) }

    private suspend fun <T> runVision(
        imageJpeg: ByteArray,
        prompt: String,
        parse: (String) -> T
    ): Result<T> = withContext(Dispatchers.IO) {
        if (!config.isUsable) return@withContext Result.failure(VisionNotConfiguredException())
        if (imageJpeg.isEmpty()) return@withContext Result.failure(VisionRequestException("Empty image"))

        try {
            val body = JSONObject().apply {
                put("model", config.model)
                put("temperature", 0)
                put("stream", false)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", JSONArray().apply {
                            put(JSONObject().apply {
                                put("type", "text")
                                put("text", prompt)
                            })
                            put(JSONObject().apply {
                                put("type", "image_url")
                                put("image_url", JSONObject().put(
                                    "url",
                                    "data:image/jpeg;base64,${android.util.Base64.encodeToString(imageJpeg, android.util.Base64.NO_WRAP)}"
                                ))
                            })
                        })
                    })
                })
            }

            val requestBuilder = Request.Builder()
                .url(config.completionsUrl())
                .post(body.toString().toRequestBody("application/json".toMediaType()))
            if (config.apiKey.isNotBlank()) {
                requestBuilder.header("Authorization", "Bearer ${config.apiKey}")
            }

            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        VisionRequestException("Vision request failed (${response.code}). Check model and server.")
                    )
                }
                val content = extractAssistantContent(text)
                    ?: return@withContext Result.failure(VisionRequestException("Vision response contained no message"))
                Result.success(parse(content))
            }
        } catch (e: VisionRequestException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(VisionRequestException(e.message ?: "Vision request failed"))
        }
    }

    private fun extractAssistantContent(raw: String): String? = runCatching {
        JSONObject(raw)
            .getJSONArray("choices")
            .getJSONObject(0)
            .getJSONObject("message")
            .getString("content")
    }.getOrNull()

    companion object {
        const val LABEL_PROMPT =
            "Read this nutrition label. Reply with ONLY a JSON object with keys: " +
                "product_name (string or null), brand (string or null), calories (number per 100 g), " +
                "protein (number per 100 g), carbs (number per 100 g), fat (number per 100 g), " +
                "confidence (\"high\", \"medium\", or \"low\"). Use per-100 g values only. " +
                "If a value is unreadable, use null and lower confidence. No prose."

        const val INGREDIENTS_PROMPT =
            "Read this ingredient list. Reply with ONLY a JSON object with keys: " +
                "product_name (string or null), ingredients (string, exact list), " +
                "high_fodmap_triggers (array of strings found in the list), " +
                "calories (number per 100 g or null), protein (number or null), carbs (number or null), " +
                "fat (number or null), confidence (\"high\", \"medium\", or \"low\"). " +
                "Estimate macros only if the label shows enough information; otherwise use null. No prose."
    }
}

object VisionResponseParser {

    fun parseLabel(content: String): VisionLabelResult {
        val json = extractJson(content)
        val macros = VisionMacros(
            calories = requireNumber(json, "calories"),
            protein = requireNumber(json, "protein"),
            carbs = requireNumber(json, "carbs"),
            fat = requireNumber(json, "fat")
        )
        return VisionLabelResult(
            productName = json.optStringOrNull("product_name"),
            brand = json.optStringOrNull("brand"),
            macros = macros,
            confidence = json.optString("confidence", "low"),
            rawJson = json.toString()
        )
    }

    fun parseIngredients(content: String): VisionIngredientResult {
        val json = extractJson(content)
        val ingredients = json.optString("ingredients", "").trim()
        if (ingredients.isBlank()) throw VisionRequestException("Vision response had no ingredient text")
        val triggers = json.optJSONArray("high_fodmap_triggers")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { value -> value.isNotBlank() } }
        }.orEmpty()
        val macros = if (
            json.hasNumber("calories") || json.hasNumber("protein") || json.hasNumber("carbs") || json.hasNumber("fat")
        ) {
            VisionMacros(
                calories = json.optDouble("calories", 0.0).toFloat(),
                protein = json.optDouble("protein", 0.0).toFloat(),
                carbs = json.optDouble("carbs", 0.0).toFloat(),
                fat = json.optDouble("fat", 0.0).toFloat()
            )
        } else null
        return VisionIngredientResult(
            productName = json.optStringOrNull("product_name"),
            ingredientsText = ingredients,
            aiTriggerWords = triggers,
            macros = macros,
            confidence = json.optString("confidence", "low"),
            rawJson = json.toString()
        )
    }

    private fun extractJson(content: String): JSONObject {
        val start = content.indexOf('{')
        val end = content.lastIndexOf('}')
        if (start < 0 || end <= start) throw VisionRequestException("Vision response was not JSON")
        return runCatching { JSONObject(content.substring(start, end + 1)) }
            .getOrElse { throw VisionRequestException("Vision response JSON could not be parsed") }
    }

    private fun requireNumber(json: JSONObject, key: String): Float {
        if (!json.hasNumber(key)) throw VisionRequestException("Vision response missing '$key'")
        return json.getDouble(key).toFloat()
    }

    private fun JSONObject.hasNumber(key: String): Boolean =
        has(key) && !isNull(key) && opt(key) is Number

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotBlank() }
}
