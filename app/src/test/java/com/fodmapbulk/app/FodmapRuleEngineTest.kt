package com.fodmapbulk.app

import com.fodmapbulk.app.domain.engine.FodmapRuleEngine
import com.fodmapbulk.app.domain.model.FodmapRisk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FodmapRuleEngineTest {

    @Test
    fun testDetectsRedFlagsInEnglishAndFrench() {
        val garlicResult = FodmapRuleEngine.analyzePackaged("Tomatoes, garlic, olive oil, basil")
        assertEquals(FodmapRisk.RED, garlicResult.risk)
        assertTrue(garlicResult.flaggedTriggers.contains("Garlic (Ail)"))

        val ailResult = FodmapRuleEngine.analyzePackaged("Tomates, ail en poudre, huile d'olive")
        assertEquals(FodmapRisk.RED, ailResult.risk)
        assertTrue(ailResult.flaggedTriggers.contains("Garlic (Ail)"))

        val onionResult = FodmapRuleEngine.analyzePackaged("Water, oignon, sel")
        assertEquals(FodmapRisk.RED, onionResult.risk)
        assertTrue(onionResult.flaggedTriggers.contains("Onion (Oignon)"))

        val shallotResult = FodmapRuleEngine.analyzePackaged("Sauce aux échalotes")
        assertEquals(FodmapRisk.RED, shallotResult.risk)
        assertTrue(shallotResult.flaggedTriggers.contains("Shallot (Echalote)"))
    }

    @Test
    fun testDetectsPolyolsAndSweeteners() {
        val sorbitol = FodmapRuleEngine.analyzePackaged("Sweetener (sorbitol, E420)")
        assertEquals(FodmapRisk.RED, sorbitol.risk)

        val honey = FodmapRuleEngine.analyzePackaged("Oats, honey, seeds")
        assertEquals(FodmapRisk.RED, honey.risk)

        val inulin = FodmapRuleEngine.analyzePackaged("Chicorée soluble, inuline de chicorée")
        assertEquals(FodmapRisk.RED, inulin.risk)
    }

    @Test
    fun testCautionPortionDependentIngredients() {
        val wheat = FodmapRuleEngine.analyzePackaged("Farine de blé, eau, sel, levure")
        assertEquals(FodmapRisk.AMBER, wheat.risk)
        assertTrue(wheat.flaggedTriggers.contains("Wheat flour (Farine de ble)"))

        val almonds = FodmapRuleEngine.analyzePackaged("Roasted almonds and sea salt")
        assertEquals(FodmapRisk.AMBER, almonds.risk)
        assertTrue(almonds.flaggedTriggers.contains("Almonds (Amandes)"))
    }

    @Test
    fun testGreenIngredients() {
        val rice = FodmapRuleEngine.analyzePackaged("White jasmine rice, water, sea salt")
        assertEquals(FodmapRisk.GREEN, rice.risk)
        assertTrue(rice.flaggedTriggers.isEmpty())
    }

    @Test
    fun testEmptyOrNullIngredientsReturnsAmber() {
        val empty = FodmapRuleEngine.analyzePackaged("")
        assertEquals(FodmapRisk.AMBER, empty.risk)
        assertNotNull(empty.clinicalNotes)

        val nullIngredients = FodmapRuleEngine.analyzePackaged(null)
        assertEquals(FodmapRisk.AMBER, nullIngredients.risk)
    }
}

