package com.fodmapbulk.app.ui.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.data.local.DailyMetricsDao
import com.fodmapbulk.app.data.local.WorkoutDao
import com.fodmapbulk.app.data.local.WorkoutSessionEntity
import com.fodmapbulk.app.data.local.WorkoutSetEntity
import com.fodmapbulk.app.domain.engine.GzclpProgressionEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WorkoutUiState(
    val activeTemplateName: String = "Deadlift / OHP Day (Wrist-Safe GZCLP)",
    val draftSets: List<WorkoutSetEntity> = GzclpProgressionEngine.deadliftOhpTemplate(),
    val sessionNotes: String = "",
    val restSecondsRemaining: Int = 0,
    val restTimerRunning: Boolean = false,
    val statusMessage: String? = null,
    val showAddSetDialog: Boolean = false
)

class WorkoutViewModel(
    private val workoutDao: WorkoutDao,
    dailyMetricsDao: DailyMetricsDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(WorkoutUiState())
    val uiState: StateFlow<WorkoutUiState> = _uiState.asStateFlow()

    val sessions: StateFlow<List<WorkoutSessionEntity>> = workoutDao.observeSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allSets: StateFlow<List<WorkoutSetEntity>> = workoutDao.observeAllSets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val leftWristPain: StateFlow<Int> = dailyMetricsDao.observeLatest()
        .map { it?.leftWristPain ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private var timerJob: Job? = null

    fun loadTemplate(isDeadliftDay: Boolean) {
        val name = if (isDeadliftDay) {
            "Deadlift / OHP Day (Wrist-Safe GZCLP)"
        } else {
            "Squat / Bench Day (Wrist-Safe GZCLP)"
        }
        val sets = if (isDeadliftDay) {
            GzclpProgressionEngine.deadliftOhpTemplate()
        } else {
            GzclpProgressionEngine.squatBenchTemplate()
        }
        _uiState.update {
            it.copy(
                activeTemplateName = name,
                draftSets = sets,
                statusMessage = "Loaded template: $name"
            )
        }
    }

    fun updateDraftSetWeight(index: Int, newWeight: Float, unit: String) {
        _uiState.update { state ->
            val updated = state.draftSets.mapIndexed { idx, s ->
                if (idx == index) {
                    val temp = s.copy(weightValue = newWeight, weightUnit = unit)
                    val advice = GzclpProgressionEngine.evaluateSet(temp)
                    temp.copy(progressionHint = advice.message)
                } else s
            }
            state.copy(draftSets = updated)
        }
    }

    fun toggleDraftSetClean(index: Int) {
        _uiState.update { state ->
            val updated = state.draftSets.mapIndexed { idx, s ->
                if (idx == index) {
                    val temp = s.copy(completedCleanly = !s.completedCleanly)
                    val advice = GzclpProgressionEngine.evaluateSet(temp)
                    temp.copy(progressionHint = advice.message)
                } else s
            }
            state.copy(draftSets = updated)
        }
    }

    fun updateDraftSetAmrap(index: Int, amrap: Int?) {
        _uiState.update { state ->
            val updated = state.draftSets.mapIndexed { idx, s ->
                if (idx == index) {
                    val temp = s.copy(amrapReps = amrap)
                    val advice = GzclpProgressionEngine.evaluateSet(temp)
                    temp.copy(progressionHint = advice.message)
                } else s
            }
            state.copy(draftSets = updated)
        }
    }

    fun removeDraftSet(index: Int) {
        _uiState.update { state ->
            state.copy(draftSets = state.draftSets.filterIndexed { i, _ -> i != index })
        }
    }

    fun openAddSetDialog() = _uiState.update { it.copy(showAddSetDialog = true) }
    fun closeAddSetDialog() = _uiState.update { it.copy(showAddSetDialog = false) }

    fun addCustomDraftSet(
        exerciseName: String,
        tier: String,
        sets: Int,
        reps: Int,
        amrapReps: Int?,
        weightValue: Float,
        weightUnit: String,
        rpe: Float?,
        completedCleanly: Boolean
    ) {
        val base = WorkoutSetEntity(
            sessionId = 0,
            exerciseName = exerciseName.trim(),
            tier = tier,
            sets = sets,
            reps = reps,
            amrapReps = amrapReps,
            weightValue = weightValue,
            weightUnit = weightUnit,
            rpe = rpe,
            completedCleanly = completedCleanly,
            orderIndex = _uiState.value.draftSets.size
        )
        val advice = GzclpProgressionEngine.evaluateSet(base)
        val withHint = base.copy(progressionHint = advice.message)
        _uiState.update {
            it.copy(
                draftSets = it.draftSets + withHint,
                showAddSetDialog = false
            )
        }
    }

    fun updateSessionNotes(notes: String) {
        _uiState.update { it.copy(sessionNotes = notes) }
    }

    fun saveSession() {
        val state = _uiState.value
        if (state.draftSets.isEmpty()) return
        viewModelScope.launch {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val tonnage = state.draftSets.sumOf { it.volumeKg().toDouble() }.toFloat()
            val sessionId = workoutDao.insertSession(
                WorkoutSessionEntity(
                    date = today,
                    templateName = state.activeTemplateName,
                    notes = state.sessionNotes.trim().ifBlank { null },
                    totalTonnageKg = tonnage,
                    durationMinutes = 60
                )
            )
            workoutDao.insertSets(
                state.draftSets.mapIndexed { idx, s ->
                    s.copy(id = 0, sessionId = sessionId, orderIndex = idx)
                }
            )
            _uiState.update {
                it.copy(
                    sessionNotes = "",
                    statusMessage = "✓ Saved session (${tonnage.toInt()} kg total tonnage)!"
                )
            }
        }
    }

    fun deleteSession(session: WorkoutSessionEntity) {
        viewModelScope.launch {
            workoutDao.deleteSession(session)
        }
    }

    fun startRestTimer(seconds: Int) {
        timerJob?.cancel()
        _uiState.update { it.copy(restSecondsRemaining = seconds, restTimerRunning = true) }
        timerJob = viewModelScope.launch {
            while (_uiState.value.restSecondsRemaining > 0 && _uiState.value.restTimerRunning) {
                delay(1_000L)
                _uiState.update { st ->
                    val next = (st.restSecondsRemaining - 1).coerceAtLeast(0)
                    st.copy(restSecondsRemaining = next, restTimerRunning = next > 0)
                }
            }
        }
    }

    fun stopRestTimer() {
        timerJob?.cancel()
        _uiState.update { it.copy(restSecondsRemaining = 0, restTimerRunning = false) }
    }

    class Factory(
        private val workoutDao: WorkoutDao = FodmapBulkApp.container.workoutDao,
        private val dailyMetricsDao: DailyMetricsDao = FodmapBulkApp.container.dailyMetricsDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(WorkoutViewModel::class.java)) {
                return WorkoutViewModel(workoutDao, dailyMetricsDao) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
