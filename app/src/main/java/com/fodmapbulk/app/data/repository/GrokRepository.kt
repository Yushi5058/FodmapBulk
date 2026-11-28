package com.fodmapbulk.app.data.repository

import com.fodmapbulk.app.data.remote.AiProvider
import com.fodmapbulk.app.data.remote.ApiChatMessage
import com.fodmapbulk.app.data.remote.ChatCompletionRequest
import com.fodmapbulk.app.data.remote.GrokApi
import com.fodmapbulk.app.data.remote.GrokConfig
import com.fodmapbulk.app.data.remote.GrokNetworkModule
import com.fodmapbulk.app.data.remote.GrokRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException

enum class GrokActionType {
    ADD_GROCERY,
    ADD_FRIDGE,
    ADD_MEAL,
    LOG_MEAL,
    REPLACE_PLAN,
    UNKNOWN
}

data class GrokCoachAction(
    val type: GrokActionType,
    val name: String? = null,
    val foodName: String? = null,
    val grams: Int? = null,
    val mealType: String? = null,
    val date: String? = null,
    val category: String? = null,
    val quantity: String? = null
)

data class GrokCoachReply(
    val reply: String,
    val actions: List<GrokCoachAction> = emptyList()
) {
    companion object {
        /** Defensive parser: accepts reply/answer/text and a flexible actions array. */
        fun parse(raw: String): Result<GrokCoachReply> = runCatching {
            val root = JSONObject(unwrapJson(raw))
            val reply = firstString(root, "reply", "answer", "text", "message", "content")
                ?: throw JSONException("Coach response has no reply text")
            val actions = parseActions(root.optJSONArray("actions") ?: root.optJSONArray("tool_calls"))
            GrokCoachReply(reply = reply, actions = actions)
        }

        private fun unwrapJson(raw: String): String {
            var text = raw.trim()
            if (text.startsWith("```")) {
                text = text.substringAfter('\n').substringBeforeLast("```").trim()
            }
            return text
        }

        private fun parseActions(array: JSONArray?): List<GrokCoachAction> {
            if (array == null) return emptyList()
            val parsed = mutableListOf<GrokCoachAction>()
            for (index in 0 until array.length()) {
                val item = array.opt(index)
                val obj = when (item) {
                    is JSONObject -> item
                    is String -> JSONObject().put("type", item)
                    else -> continue
                }
                val type = parseActionType(
                    firstString(obj, "type", "action", "kind", "name").orEmpty()
                )
                parsed.add(
                    GrokCoachAction(
                        type = type,
                        name = firstString(obj, "name", "item", "food", "title"),
                        foodName = firstString(obj, "foodName", "food_name", "product"),
                        grams = firstInt(obj, "grams", "quantityGrams", "quantity_grams", "qtyGrams", "amount"),
                        mealType = firstString(obj, "mealType", "meal_type", "meal", "slot"),
                        date = firstString(obj, "date", "day"),
                        category = firstString(obj, "category", "aisle"),
                        quantity = firstString(obj, "quantity", "qty", "amountText")
                    )
                )
            }
            return parsed
        }

        private fun parseActionType(raw: String): GrokActionType {
            val normalized = raw.trim().uppercase()
                .replace('-', '_')
                .replace(' ', '_')
            return when {
                normalized.contains("GROCERY") || normalized.contains("SHOPPING") -> GrokActionType.ADD_GROCERY
                normalized.contains("FRIDGE") || normalized.contains("PANTRY") -> GrokActionType.ADD_FRIDGE
                normalized.contains("PLAN") -> GrokActionType.REPLACE_PLAN
                normalized.contains("LOG") -> GrokActionType.LOG_MEAL
                normalized.contains("MEAL") -> GrokActionType.ADD_MEAL
                else -> GrokActionType.UNKNOWN
            }
        }

        private fun firstString(obj: JSONObject, vararg keys: String): String? {
            for (key in keys) {
                if (!obj.has(key) || obj.isNull(key)) continue
                val value = obj.get(key)
                val text = when (value) {
                    is String -> value.trim()
                    is Number -> value.toString()
                    is Boolean -> value.toString()
                    else -> continue
                }
                if (text.isNotBlank()) return text
            }
            return null
        }

        private fun firstInt(obj: JSONObject, vararg keys: String): Int? {
            for (key in keys) {
                if (!obj.has(key) || obj.isNull(key)) continue
                val value = obj.get(key)
                val digits = when (value) {
                    is Number -> value.toInt().toString()
                    is String -> Regex("\\d+").find(value)?.value
                    else -> null
                }
                digits?.toIntOrNull()?.let { return it }
            }
            return null
        }
    }
}

class GrokRepository(
    private val configStore: AiConfigStore,
    private val apiFactory: (GrokConfig) -> GrokApi = { GrokNetworkModule.provideApi(it) }
) {
    suspend fun ask(
        system: String,
        userContext: String,
        history: List<Pair<String, String>>
    ): Result<GrokCoachReply> = withContext(Dispatchers.IO) {
        val config = configStore.config()
        val provider = config.provider

        if (!config.enabled) {
            return@withContext Result.failure(friendlyFailure(IllegalStateException("Disabled"), provider))
        }
        if (config.baseUrl.isBlank()) {
            return@withContext Result.failure(
                friendlyFailure(IllegalStateException("Missing endpoint"), provider)
            )
        }
        if (provider == AiProvider.XAI && config.apiKey.isBlank()) {
            return@withContext Result.failure(
                friendlyFailure(IllegalStateException("Missing key"), provider)
            )
        }

        try {
            val api = apiFactory(config)
            val text = when (provider) {
                AiProvider.XAI -> {
                    val request = GrokRequest(
                        model = config.model,
                        instructions = system.trim(),
                        input = buildInput(history, userContext)
                    )
                    api.createResponse(request).extractText()
                }
                else -> {
                    val request = ChatCompletionRequest(
                        model = config.model,
                        messages = buildMessages(system, history, userContext)
                    )
                    api.createChatCompletion(request).extractText()
                }
            } ?: return@withContext Result.failure(
                friendlyFailure(IllegalStateException("Empty output"), provider)
            )

            GrokCoachReply.parse(text).fold(
                onSuccess = { Result.success(it) },
                onFailure = { Result.failure(friendlyFailure(it, provider)) }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(friendlyFailure(e, provider))
        }
    }

    private fun buildMessages(
        system: String,
        history: List<Pair<String, String>>,
        userContext: String
    ): List<ApiChatMessage> {
        val messages = mutableListOf(ApiChatMessage("system", compact(system, 2000)))
        history.takeLast(8).forEach { (first, second) ->
            val candidate = first.trim().lowercase()
            val rolePair = candidate == "user" || candidate == "assistant" || candidate == "coach"
            val role = when {
                rolePair && candidate == "coach" -> "assistant"
                rolePair -> candidate
                else -> "user"
            }
            val content = if (rolePair) second else "$first → $second"
            messages += ApiChatMessage(role, compact(content, 300))
        }
        messages += ApiChatMessage(
            "user",
            "Current local context (JSON):\n${compact(userContext, 5200)}"
        )
        return messages
    }

    private fun buildInput(history: List<Pair<String, String>>, userContext: String): String {
        val builder = StringBuilder()
        history.takeLast(8).forEach { (first, second) ->
            val candidate = first.trim().lowercase()
            val rolePair = candidate == "user" || candidate == "assistant" || candidate == "coach"
            val role = when {
                rolePair && candidate == "coach" -> "assistant"
                rolePair -> candidate
                else -> "user"
            }
            val content = if (rolePair) second else "$first → $second"
            builder.append(role.replaceFirstChar { it.uppercase() })
                .append(": ")
                .append(compact(content, 300))
                .append('\n')
        }
        builder.append("Current local context (JSON):\n")
            .append(compact(userContext, 5200))
        return builder.toString().take(6000)
    }

    private fun compact(text: String, maxLen: Int): String =
        text.replace(Regex("\\s+"), " ").trim().take(maxLen)

    /** UI only ever receives human-readable failures, never raw HTTP/JSON exceptions. */
    private fun friendlyFailure(error: Throwable, provider: AiProvider): Exception {
        val label = provider.label
        return when (error) {
            is HttpException -> Exception(
                when (error.code()) {
                    401, 403 -> "$label rejected the API key. Check provider settings."
                    404 -> "$label endpoint not found. Base URL must end in /v1/. Offline coach still available."
                    429 -> "$label rate limit reached. Offline coach still available."
                    in 400..499 -> "$label rejected the request. Check the model name. Offline coach still available."
                    else -> "$label service is unavailable. Offline coach still available."
                }
            )
            is IOException -> Exception(
                "No connection to $label. Check the server and base URL. Offline coach still available."
            )
            is JSONException -> Exception("$label returned an unexpected reply. Offline coach still available.")
            else -> Exception("$label is unavailable right now. Offline coach still available.")
        }
    }
}
