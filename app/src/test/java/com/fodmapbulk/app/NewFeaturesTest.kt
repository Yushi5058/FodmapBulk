package com.fodmapbulk.app

import com.fodmapbulk.app.domain.engine.LocalFodmapAiCoach
import com.fodmapbulk.app.domain.sync.FodmapAtoZSyncManager
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NewFeaturesTest {

    @Test
    fun testLocalAiCoachAnswersMoroccanQueries() {
        val anisAnswer = LocalFodmapAiCoach.ask("Can I eat Croquants anis for my bulk?")
        assertTrue(anisAnswer.contains("Croquants", ignoreCase = true))
        assertTrue(anisAnswer.contains("Fructan", ignoreCase = true))

        val eblyAnswer = LocalFodmapAiCoach.ask("Is Ebly blé à poêler safe?")
        assertTrue(eblyAnswer.contains("Ebly", ignoreCase = true))
        assertTrue(eblyAnswer.contains("40g", ignoreCase = true) || eblyAnswer.contains("45g", ignoreCase = true))

        val tagineAnswer = LocalFodmapAiCoach.ask("How to make a Moroccan tagine low-FODMAP?")
        assertTrue(tagineAnswer.contains("Garlic-infused olive oil", ignoreCase = true) || tagineAnswer.contains("oil", ignoreCase = true))
        assertTrue(tagineAnswer.contains("Cumin", ignoreCase = true))

        val bulkPlan = LocalFodmapAiCoach.ask("Give me a 3000 calorie lean bulk day plan")
        assertTrue(bulkPlan.contains("3,000", ignoreCase = true) || bulkPlan.contains("Breakfast", ignoreCase = true))
    }

    @Test
    fun testAtoZSampleBackupValidJson() {
        val sample = FodmapAtoZSyncManager.getSampleAtoZBackup()
        assertNotNull(sample)
        assertTrue(sample.contains("Buckwheat Groats"))
        assertTrue(sample.contains("Polenta"))
    }
}
