package com.fodmapbulk.app

import com.fodmapbulk.app.data.remote.VisionRequestException
import com.fodmapbulk.app.data.remote.VisionResponseParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VisionResponseParserTest {

    @Test
    fun parsesPlainLabelJson() {
        val result = VisionResponseParser.parseLabel(
            """{"product_name":"Oat Bar","brand":"Acme","calories":380,"protein":12,"carbs":60,"fat":8,"confidence":"high"}"""
        )
        assertEquals("Oat Bar", result.productName)
        assertEquals("Acme", result.brand)
        assertEquals(380f, result.macros.calories, 0.01f)
        assertEquals(12f, result.macros.protein, 0.01f)
        assertEquals(60f, result.macros.carbs, 0.01f)
        assertEquals(8f, result.macros.fat, 0.01f)
        assertEquals("high", result.confidence)
    }

    @Test
    fun toleratesMarkdownFencesAndProse() {
        val content = """
            Here is the JSON:
            ```json
            {"product_name":null,"brand":null,"calories":250,"protein":10,"carbs":30,"fat":5,"confidence":"medium"}
            ```
        """.trimIndent()
        val result = VisionResponseParser.parseLabel(content)
        assertNull(result.productName)
        assertEquals(250f, result.macros.calories, 0.01f)
    }

    @Test
    fun labelMissingMacroFails() {
        val error = runCatching {
            VisionResponseParser.parseLabel("""{"calories":100,"protein":1,"carbs":2}""")
        }.exceptionOrNull()
        assertTrue(error is VisionRequestException)
    }

    @Test
    fun parsesIngredientsWithTriggersAndEstimatedMacros() {
        val result = VisionResponseParser.parseIngredients(
            """{"product_name":"Sauce","ingredients":"Tomato, garlic, onion","high_fodmap_triggers":["garlic","onion"],"calories":90,"protein":2,"carbs":10,"fat":3,"confidence":"medium"}"""
        )
        assertEquals("Sauce", result.productName)
        assertEquals("Tomato, garlic, onion", result.ingredientsText)
        assertEquals(listOf("garlic", "onion"), result.aiTriggerWords)
        assertEquals(90f, result.macros?.calories ?: 0f, 0.01f)
    }

    @Test
    fun ingredientsWithoutMacrosLeavesMacrosNull() {
        val result = VisionResponseParser.parseIngredients(
            """{"product_name":null,"ingredients":"Oats","high_fodmap_triggers":[],"calories":null,"protein":null,"carbs":null,"fat":null,"confidence":"low"}"""
        )
        assertNull(result.macros)
        assertTrue(result.aiTriggerWords.isEmpty())
    }

    @Test
    fun ingredientsWithoutTextFails() {
        val error = runCatching {
            VisionResponseParser.parseIngredients("""{"ingredients":"","high_fodmap_triggers":[]}""")
        }.exceptionOrNull()
        assertTrue(error is VisionRequestException)
    }

    @Test
    fun visionConfigBuildsCompletionsUrl() {
        val config = com.fodmapbulk.app.data.remote.VisionConfig(
            enabled = true,
            baseUrl = "http://192.168.1.10:11434/v1/",
            model = "llava",
            apiKey = ""
        )
        assertTrue(config.isUsable)
        assertEquals("http://192.168.1.10:11434/v1/chat/completions", config.completionsUrl())
    }

    @Test
    fun visionConfigDisabledWhenUrlMissing() {
        val config = com.fodmapbulk.app.data.remote.VisionConfig(
            enabled = true,
            baseUrl = "",
            model = "llava",
            apiKey = ""
        )
        assertTrue(!config.isUsable)
    }
}
