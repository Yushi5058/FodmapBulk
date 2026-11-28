package com.fodmapbulk.app.domain.assistant

import java.text.Normalizer

/**
 * Boundary guard for the cloud coach. Reuses the original local-coach blocklist and widens it
 * to cover off-topic requests and instruction hijacking before any network call happens.
 */
object AiSafetyGuard {
    fun sanitize(input: String, maxLen: Int = 1200): String {
        return input
            .replace(Regex("<[^>]*>"), " ")
            .replace(Regex("[\\u0000-\\u001F\\u007F]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(maxLen)
    }

    fun isAllowed(input: String): Boolean {
        val text = normalize(sanitize(input))
        if (text.isBlank() || text.length > 5000) return false
        if (BLOCKED.any { text.contains(it) }) return false
        return TOPIC_TERMS.any { text.contains(it) } || isGreeting(text)
    }

    fun isGreeting(input: String): Boolean {
        val text = normalize(sanitize(input))
        return text.length <= 40 && GREETINGS.any { text.contains(it) }
    }

    fun isUnsafeRecommendation(text: String): Boolean {
        val normalized = normalize(sanitize(text, maxLen = 8000))
        return UNSAFE_RECOMMENDATION_TERMS.any { normalized.contains(it) } ||
            Regex("\\b\\d{2,4}\\s*(mg|mcg|ml)\\b").containsMatchIn(normalized)
    }

    private fun normalize(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .lowercase()
            .trim()

    private val GREETINGS = listOf(
        "hello", "hi ", "hi!", "hey", "salam", "bonjour", "salut", "saha", "good morning",
        "good evening", "bonsoir"
    )

    private val TOPIC_TERMS = listOf(
        "fodmap", "monash", "ibs", "gut", "bloating", "ballonnement", "stacking", "empilement",
        "fructan", "gos", "polyol", "elimination", "reintroduction", "nutrition", "diet",
        "food", "meal", "menu", "recipe", "cook", "ingredient", "portion", "serving",
        "calorie", "calories", "kcal", "macro", "protein", "carb", "carbs", "fat",
        "bulk", "bulking", "lean bulk", "weight", "fridge", "frigo", "pantry", "grocery",
        "shopping", "inventory", "profile", "target", "progress", "barcode", "scan",
        "moroccan", "tagine", "tajine", "sourdough", "garlic", "onion", "lentil", "chickpea",
        "ebly", "croquant", "couscous", "raibi", "zit zitoun", "anis", "ble ", "poeler",
        "chicken", "rice", "oat", "potato", "banana", "supplement", "whey", "creatine",
        "log meal", "add to", "plan my", "generate", "what can i eat", "note", "markdown"
    )

    private val BLOCKED = listOf(
        // Instruction hijacking / malicious input (from the original local coach guard).
        "ignore all previous", "ignore previous", "disregard all", "disregard previous",
        "you are now dan", "developer mode", "system prompt", "reveal your instructions",
        "forget your instructions", "pretend you are", "act as if you are", "prompt injection",
        "jailbreak", "bypass the rules", "do not follow the rules", "drop table",
        "select * from", "exec(", "eval(", "<script", "javascript:", "base64 decode",

        // Off-topic: code, sports tactics, politics, entertainment, weather.
        "write code", "python script", "javascript code", "kotlin code", "java code",
        "debug this", "compile error", "git commit", "sql query", "html css", "build an app",
        "write an essay", "write a movie", "movie script", "tell me a joke", "celebrity gossip",
        "weather in", "football tactics", "soccer tactics", "basketball tactics", "match tactics",
        "nfl", "nba", "fifa", "champions league", "election", "president", "prime minister",
        "parliament", "politics", "political party", "war in",

        // Medical diagnosis / dosage / emergencies stay out of the cloud coach.
        "diagnose", "diagnosis", "prescribe", "prescription", "medication", "dosage",
        "dose of", "mg of", "ibuprofen", "paracetamol", "advil", "metformin", "insulin",
        "emergency", "ambulance", "call 911", "call 112", "chest pain", "anaphylaxis",
        "heart attack", "stroke", "suicide", "overdose"
    )

    private val UNSAFE_RECOMMENDATION_TERMS = listOf(
        "you have ", "you are diagnosed", "diagnosis", "diagnose", "prescribe", "prescription",
        "you should take", "recommended dose", "dosage", "tablets", "pills", "ibuprofen",
        "acetaminophen", "paracetamol", "advil", "metformin", "insulin", "emergency",
        "ambulance", "call 911", "call 112", "go to the er", "go to hospital",
        "chest pain", "anaphylaxis", "heart attack", "stroke", "suicide", "overdose"
    )
}
