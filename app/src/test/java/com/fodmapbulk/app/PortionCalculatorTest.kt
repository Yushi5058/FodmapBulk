package com.fodmapbulk.app

import com.fodmapbulk.app.data.local.FoodEntity
import com.fodmapbulk.app.domain.engine.PortionCalculator
import com.fodmapbulk.app.domain.model.FodmapRisk
import org.junit.Assert.assertEquals
import org.junit.Test

class PortionCalculatorTest {

    private val sampleFood = FoodEntity(
        id = 1,
        nameEn = "Rolled Oats",
        nameFr = "Flocons d'avoine",
        category = "Grain",
        caloriesPer100g = 389f,
        proteinPer100g = 16.9f,
        carbsPer100g = 66.3f,
        fatPer100g = 6.9f,
        greenMaxGrams = 52,
        amberMaxGrams = 75,
        primaryFodmapSubgroup = "GOS / fructans",
        notes = "Limit dry oats"
    )

    @Test
    fun testGreenPortion() {
        val result = PortionCalculator.analyze(sampleFood, 50)
        assertEquals(FodmapRisk.GREEN, result.risk)
        assertEquals(50, result.grams)
        assertEquals(389f * 0.5f, result.calories, 0.05f)
        assertEquals(16.9f * 0.5f, result.protein, 0.05f)
        assertEquals(50f / 52f, result.stackingLoad, 0.01f)
    }

    @Test
    fun testAmberPortion() {
        val result = PortionCalculator.analyze(sampleFood, 65)
        assertEquals(FodmapRisk.AMBER, result.risk)
        assertEquals(65, result.grams)
        assertEquals(65f / 52f, result.stackingLoad, 0.01f)
    }

    @Test
    fun testRedPortion() {
        val result = PortionCalculator.analyze(sampleFood, 100)
        assertEquals(FodmapRisk.RED, result.risk)
        assertEquals(100, result.grams)
        assertEquals(100f / 52f, result.stackingLoad, 0.01f)
    }

    @Test
    fun testZeroAndNegativeGrams() {
        val result = PortionCalculator.analyze(sampleFood, -20)
        assertEquals(0, result.grams)
        assertEquals(0f, result.calories, 0.001f)
        assertEquals(FodmapRisk.GREEN, result.risk)
    }
}

