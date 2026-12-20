package com.fodmapbulk.app

import com.fodmapbulk.app.data.local.ReintroTrialEntity
import com.fodmapbulk.app.domain.engine.ReintroProgram
import com.fodmapbulk.app.domain.engine.ReintroVerdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReintroProgramTest {

    private fun trial(
        d1: Int = 5,
        d2: Int = 15,
        d3: Int = 40,
        s1: Int? = null,
        s2: Int? = null,
        s3: Int? = null
    ) = ReintroTrialEntity(
        id = 1,
        triggerName = "Greek yogurt",
        fodmapGroup = "Lactose",
        startDate = "2026-12-20",
        day1DoseGrams = d1,
        day2DoseGrams = d2,
        day3DoseGrams = d3,
        day1Score = s1,
        day2Score = s2,
        day3Score = s3
    )

    @Test
    fun pendingUntilEveryDayScored() {
        assertEquals(ReintroVerdict.PENDING, ReintroProgram.verdictFor(null, null, null))
        assertEquals(ReintroVerdict.PENDING, ReintroProgram.verdictFor(2, null, null))
        assertEquals(ReintroVerdict.PENDING, ReintroProgram.verdictFor(2, 3, null))
    }

    @Test
    fun passWhenAllDaysTolerated() {
        assertEquals(ReintroVerdict.PASS, ReintroProgram.verdictFor(0, 2, 3))
    }

    @Test
    fun failImmediatelyOnClearReaction() {
        assertEquals(ReintroVerdict.FAIL, ReintroProgram.verdictFor(1, 7, null))
        assertEquals(ReintroVerdict.FAIL, ReintroProgram.verdictFor(10, null, null))
    }

    @Test
    fun inconclusiveForMildSymptoms() {
        assertEquals(ReintroVerdict.INCONCLUSIVE, ReintroProgram.verdictFor(1, 4, 2))
        assertEquals(ReintroVerdict.INCONCLUSIVE, ReintroProgram.verdictFor(6, 6, 6))
    }

    @Test
    fun nextDayWalksForward() {
        assertEquals(1, ReintroProgram.nextUnscoredDay(null, null, null))
        assertEquals(2, ReintroProgram.nextUnscoredDay(1, null, null))
        assertEquals(3, ReintroProgram.nextUnscoredDay(1, 2, null))
        assertNull(ReintroProgram.nextUnscoredDay(1, 2, 3))
    }

    @Test
    fun loggingScoreClampsAndStampsVerdict() {
        val updated = ReintroProgram.withScore(trial(), 1, 12)
        assertEquals(10, updated.day1Score)
        assertEquals("FAIL", updated.verdict)
        assertNotNull(updated.completedAt)

        val tolerated = ReintroProgram.withScore(
            trial(s1 = 1, s2 = 1),
            3,
            2
        )
        assertEquals("PASS", tolerated.verdict)
    }

    @Test
    fun clearingAScoreReturnsTrialToPending() {
        val done = trial(s1 = 1, s2 = 1, s3 = 1).copy(verdict = "PASS")
        val cleared = ReintroProgram.withScore(done, 3, null)
        assertEquals("PENDING", cleared.verdict)
        assertNull(cleared.completedAt)
    }

    @Test
    fun progressExposesDosesAndCompletion() {
        val progress = ReintroProgram.progress(trial(s1 = 1))
        assertEquals("Greek yogurt", progress.triggerName)
        assertEquals(3, progress.days.size)
        assertEquals(5, progress.days[0].doseGrams)
        assertEquals(15, progress.days[1].doseGrams)
        assertEquals(40, progress.days[2].doseGrams)
        assertEquals(1, progress.completedDays)
        assertEquals(2, progress.nextDay)
        assertEquals(ReintroVerdict.PENDING, progress.verdict)
    }

    @Test
    fun doseValidationRejectsBadSequences() {
        assertNull(ReintroProgram.validateDoses(5, 15, 40))
        assertNotNull(ReintroProgram.validateDoses(0, 15, 40))
        assertNotNull(ReintroProgram.validateDoses(20, 10, 40))
        assertNotNull(ReintroProgram.validateDoses(5, 15, 900))
    }

    @Test
    fun nextDoseDoublesWithinLimits() {
        assertEquals(10, ReintroProgram.suggestNextDose(5))
        assertEquals(30, ReintroProgram.suggestNextDose(15))
        assertEquals(500, ReintroProgram.suggestNextDose(400))
        assertTrue(ReintroProgram.suggestNextDose(1) >= 1)
    }

    @Test
    fun verdictParsesFromStorageAndDefaultsToPending() {
        assertEquals(ReintroVerdict.PASS, ReintroVerdict.fromStorage("pass"))
        assertEquals(ReintroVerdict.FAIL, ReintroVerdict.fromStorage("FAIL"))
        assertEquals(ReintroVerdict.PENDING, ReintroVerdict.fromStorage("garbage"))
        assertEquals(ReintroVerdict.PENDING, ReintroVerdict.fromStorage(null))
    }
}
