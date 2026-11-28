package com.fodmapbulk.app

import com.fodmapbulk.app.data.repository.GrokActionType
import com.fodmapbulk.app.data.repository.GrokCoachReply
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GrokCoachReplyTest {

    @Test
    fun parsesFlexibleReplyKeysAndActions() {
        val json = JSONObject().apply {
            put("answer", "Use rice cakes with peanut butter.")
            put(
                "actions", JSONArray().apply {
                    put(
                        JSONObject().apply {
                            put("type", "ADD_GROCERY")
                            put("name", "rice cakes")
                            put("quantity", "200g")
                        }
                    )
                    put(
                        JSONObject().apply {
                            put("action", "log_meal")
                            put("foodName", "chicken")
                            put("grams", 150)
                            put("mealType", "Lunch")
                            put("date", "2026-11-28")
                        }
                    )
                }
            )
        }.toString()

        val parsed = GrokCoachReply.parse(json).getOrThrow()

        assertEquals("Use rice cakes with peanut butter.", parsed.reply)
        assertEquals(2, parsed.actions.size)
        assertEquals(GrokActionType.ADD_GROCERY, parsed.actions[0].type)
        assertEquals("rice cakes", parsed.actions[0].name)
        assertEquals("200g", parsed.actions[0].quantity)
        assertEquals(GrokActionType.LOG_MEAL, parsed.actions[1].type)
        assertEquals("chicken", parsed.actions[1].foodName)
        assertEquals(150, parsed.actions[1].grams)
        assertEquals("Lunch", parsed.actions[1].mealType)
        assertEquals("2026-11-28", parsed.actions[1].date)
    }

    @Test
    fun parsesTextKeyAndEmptyActions() {
        val json = JSONObject().apply {
            put("text", "Add only fridge items.")
            put("actions", JSONArray())
        }.toString()

        val parsed = GrokCoachReply.parse(json).getOrThrow()

        assertEquals("Add only fridge items.", parsed.reply)
        assertTrue(parsed.actions.isEmpty())
    }

    @Test
    fun malformedPayloadFailsWithoutThrowing() {
        assertTrue(GrokCoachReply.parse("{not-json").isFailure)
        assertTrue(GrokCoachReply.parse("{\"actions\":[]}").isFailure)
    }
}
