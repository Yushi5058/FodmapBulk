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
        assertTrue(garlicResult.flaggedTriggers.any { it.startsWith("Garlic") })

        val ailResult = FodmapRuleEngine.analyzePackaged("Tomates, ail en poudre, huile d'olive")
        assertEquals(FodmapRisk.RED, ailResult.risk)
        assertTrue(ailResult.flaggedTriggers.any { it.startsWith("Garlic") })

        val onionResult = FodmapRuleEngine.analyzePackaged("Water, oignon, sel")
        assertEquals(FodmapRisk.RED, onionResult.risk)
        assertTrue(onionResult.flaggedTriggers.any { it.startsWith("Onion") })

        val shallotResult = FodmapRuleEngine.analyzePackaged("Sauce aux échalotes")
        assertEquals(FodmapRisk.RED, shallotResult.risk)
        assertTrue(shallotResult.flaggedTriggers.any { it.startsWith("Shallot") })
    }

    @Test
    fun testDetectsRedFlagsInGermanAndSpanish() {
        val knoblauchResult = FodmapRuleEngine.analyzePackaged("Tomaten, Knoblauchpulver, Olivenöl")
        assertEquals(FodmapRisk.RED, knoblauchResult.risk)
        assertTrue(knoblauchResult.flaggedTriggers.any { it.startsWith("Garlic") })

        val ajoResult = FodmapRuleEngine.analyzePackaged("Tomate frito, ajo, cebolla picada")
        assertEquals(FodmapRisk.RED, ajoResult.risk)
        assertTrue(ajoResult.flaggedTriggers.any { it.startsWith("Garlic") })
        assertTrue(ajoResult.flaggedTriggers.any { it.startsWith("Onion") })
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
        assertTrue(wheat.flaggedTriggers.any { it.startsWith("Wheat flour") })

        val almonds = FodmapRuleEngine.analyzePackaged("Roasted almonds and sea salt")
        assertEquals(FodmapRisk.AMBER, almonds.risk)
        assertTrue(almonds.flaggedTriggers.any { it.startsWith("Almonds") })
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

