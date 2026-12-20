package com.fodmapbulk.app.data.repository

import com.fodmapbulk.app.data.local.ReintroTrialDao
import com.fodmapbulk.app.data.local.ReintroTrialEntity
import com.fodmapbulk.app.domain.engine.ReintroProgram
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReintroRepository(
    private val dao: ReintroTrialDao
) {
    fun observeTrials() = dao.observeAll()
    fun observeActive() = dao.observeActive()

    suspend fun startTrial(
        triggerName: String,
        fodmapGroup: String,
        day1: Int,
        day2: Int,
        day3: Int,
        notes: String? = null
    ): Long {
        val name = triggerName.trim()
        require(name.isNotBlank()) { "Trigger food is required" }
        ReintroProgram.validateDoses(day1, day2, day3)?.let { throw IllegalArgumentException(it) }
        return dao.insert(
            ReintroTrialEntity(
                triggerName = name,
                fodmapGroup = fodmapGroup,
                startDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
                day1DoseGrams = day1,
                day2DoseGrams = day2,
                day3DoseGrams = day3,
                notes = notes?.trim()?.ifBlank { null }
            )
        )
    }

    suspend fun logDayScore(trialId: Long, day: Int, score: Int?) {
        val trial = dao.getById(trialId) ?: return
        dao.update(ReintroProgram.withScore(trial, day, score))
    }

    suspend fun updateNotes(trialId: Long, notes: String?) {
        val trial = dao.getById(trialId) ?: return
        dao.update(trial.copy(notes = notes?.trim()?.ifBlank { null }))
    }

    suspend fun deleteTrial(trial: ReintroTrialEntity) = dao.delete(trial)
}
