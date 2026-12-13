package com.fodmapbulk.app

import com.fodmapbulk.app.domain.engine.GzclpProgram
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GzclpProgramTest {

    @Test
    fun t1CleanAddsLoadAndKeepsStage() {
        val step = GzclpProgram.nextStep("T1", 0, 80f, "kg", completedCleanly = true, amrapReps = 4)
        assertEquals(82.5f, step.weightValue, 0.01f)
        assertEquals(0, step.stage)
        assertEquals("5x3+", step.scheme.label)
        assertFalse(step.reset)
    }

    @Test
    fun t1MissWalksTheLadderThenResets() {
        val toSixByTwo = GzclpProgram.nextStep("T1", 0, 100f, "kg", completedCleanly = false)
        assertEquals(1, toSixByTwo.stage)
        assertEquals("6x2+", toSixByTwo.scheme.label)
        assertEquals(100f, toSixByTwo.weightValue, 0.01f)

        val toTenByOne = GzclpProgram.nextStep("T1", 1, 100f, "kg", completedCleanly = false)
        assertEquals(2, toTenByOne.stage)
        assertEquals("10x1+", toTenByOne.scheme.label)

        val reset = GzclpProgram.nextStep("T1", 2, 100f, "kg", completedCleanly = false)
        assertEquals(0, reset.stage)
        assertTrue(reset.reset)
        assertEquals(85f, reset.weightValue, 0.01f)
    }

    @Test
    fun t2LadderUsesEightAndSix() {
        assertEquals("3x8", GzclpProgram.nextStep("T2", 0, 40f, "kg", false).scheme.label)
        assertEquals("3x6", GzclpProgram.nextStep("T2", 1, 40f, "kg", false).scheme.label)
        val reset = GzclpProgram.nextStep("T2", 2, 40f, "kg", false)
        assertEquals("3x10", reset.scheme.label)
        assertEquals(34f, reset.weightValue, 0.01f)
        assertTrue(reset.reset)
    }

    @Test
    fun t3OnlyAddsLoadAtAmrapTarget() {
        val short = GzclpProgram.nextStep("T3", 0, 50f, "kg", completedCleanly = true, amrapReps = 24)
        assertEquals(50f, short.weightValue, 0.01f)

        val hit = GzclpProgram.nextStep("T3", 0, 50f, "kg", completedCleanly = true, amrapReps = 25)
        assertEquals(52.5f, hit.weightValue, 0.01f)
    }

    @Test
    fun poundsUseFivePoundJumps() {
        val step = GzclpProgram.nextStep("T1", 0, 185f, "lbs", completedCleanly = true)
        assertEquals(190f, step.weightValue, 0.01f)
    }

    @Test
    fun rotationCyclesA1B1A2B2() {
        assertEquals("B1", GzclpProgram.nextTemplateId("A1"))
        assertEquals("A2", GzclpProgram.nextTemplateId("B1"))
        assertEquals("B2", GzclpProgram.nextTemplateId("A2"))
        assertEquals("A1", GzclpProgram.nextTemplateId("B2"))
        assertEquals("A1", GzclpProgram.nextTemplateId(null))
        assertEquals("A1", GzclpProgram.nextTemplateId("unknown"))
    }

    @Test
    fun defaultTemplatesCoverFourDaysWithTiers() {
        val (templates, exercises) = GzclpProgram.defaultTemplates()
        assertEquals(listOf("A1", "B1", "A2", "B2"), templates.map { it.id })
        assertEquals(templates.size, exercises.map { it.templateId }.distinct().size)

        exercises.groupBy { it.templateId }.forEach { (templateId, list) ->
            assertTrue("$templateId needs a T1", list.count { it.tier == "T1" } == 1)
            assertTrue("$templateId needs a T2", list.count { it.tier == "T2" } == 1)
            assertTrue("$templateId needs T3 work", list.count { it.tier == "T3" } >= 2)
        }

        val squatDays = exercises.filter { it.exerciseName == "Barbell Back Squat" }
        assertEquals(2, squatDays.size)
    }

    @Test
    fun schemeLookupClampsStage() {
        assertEquals("3x15+", GzclpProgram.schemeFor("T3", 99).label)
        assertEquals("5x3+", GzclpProgram.schemeFor("T1", -5).label)
    }
}