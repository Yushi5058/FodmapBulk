package com.fodmapbulk.app.ui.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.data.local.DailyMetricsDao
import com.fodmapbulk.app.data.local.WorkoutDao
import com.fodmapbulk.app.data.local.WorkoutSetEntity
import com.fodmapbulk.app.data.local.WorkoutTemplateDao
import com.fodmapbulk.app.data.local.WorkoutTemplateEntity
import com.fodmapbulk.app.data.local.WorkoutTemplateExerciseEntity
import com.fodmapbulk.app.data.repository.ExercisePr
import com.fodmapbulk.app.data.repository.PreviousPerformance
import com.fodmapbulk.app.data.repository.WorkoutRepository
import com.fodmapbulk.app.domain.engine.GzclpProgram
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

data class WorkoutUiState(
    val activeTemplateId: String? = null,
    val activeTemplateTitle: String = "",
    val draftSets: List<WorkoutSetEntity> = emptyList(),
    val sessionNotes: String = "",
    val restSecondsRemaining: Int = 0,
    val restTimerRunning: Boolean = false,
    val statusMessage: String? = null,
    val showAddSetDialog: Boolean = false,
    val showTemplateEditor: Boolean = false,
    val templateTitleDraft: String = "",
    val templateExercises: List<WorkoutTemplateExerciseEntity> = emptyList(),
    val previous: Map<String, PreviousPerformance> = emptyMap(),
    val prs: List<ExercisePr> = emptyList(),
    val nextTemplateId: String = "A1",
    val isLoading: Boolean = true
)

class WorkoutViewModel(
    private val workoutDao: WorkoutDao,
    dailyMetricsDao: DailyMetricsDao,
    private val templateDao: WorkoutTemplateDao,
    private val repository: WorkoutRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WorkoutUiState())
    val uiState: StateFlow<WorkoutUiState> = _uiState.asStateFlow()

    val templates: StateFlow<List<WorkoutTemplateEntity>> = templateDao.observeTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val sessions = workoutDao.observeSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allSets = workoutDao.observeAllSets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val leftWristPain: StateFlow<Int> = dailyMetricsDao.observeLatest()
        .map { it?.leftWristPain ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureDefaultTemplates()
            val next = repository.nextTemplateId()
            selectTemplateInternal(next)
            refreshReferences()
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun selectTemplate(templateId: String) {
        viewModelScope.launch { selectTemplateInternal(templateId) }
    }

    private suspend fun selectTemplateInternal(templateId: String) {
        val template = repository.getTemplate(templateId)
        val draft = repository.buildDraft(templateId)
        _uiState.update {
            it.copy(
                activeTemplateId = templateId,
                activeTemplateTitle = template?.title ?: templateId,
                draftSets = draft,
                statusMessage = if (template != null) "Loaded ${template.title}" else null
            )
        }
    }

    private suspend fun refreshReferences() {
        val previous = repository.previousPerformances()
        val prs = repository.computePrs()
        val next = repository.nextTemplateId()
        _uiState.update { it.copy(previous = previous, prs = prs, nextTemplateId = next) }
    }

    fun updateDraftSetWeight(index: Int, newWeight: Float, unit: String) {
        updateDraftSet(index) { set ->
            val temp = set.copy(weightValue = newWeight, weightUnit = unit)
            temp.copy(progressionHint = previewHint(temp))
        }
    }

    fun updateDraftSetScheme(index: Int, sets: Int, reps: Int, amrap: Int?) {
        updateDraftSet(index) { set ->
            val temp = set.copy(sets = sets, reps = reps, amrapReps = amrap)
            temp.copy(progressionHint = previewHint(temp))
        }
    }

    fun toggleDraftSetClean(index: Int) {
        updateDraftSet(index) { set ->
            val temp = set.copy(completedCleanly = !set.completedCleanly)
            temp.copy(progressionHint = previewHint(temp))
        }
    }

    fun updateDraftSetAmrap(index: Int, amrap: Int?) {
        updateDraftSet(index) { set ->
            val temp = set.copy(amrapReps = amrap)
            temp.copy(progressionHint = previewHint(temp))
        }
    }

    private fun updateDraftSet(index: Int, transform: (WorkoutSetEntity) -> WorkoutSetEntity) {
        _uiState.update { state ->
            state.copy(
                draftSets = state.draftSets.mapIndexed { idx, set ->
                    if (idx == index) transform(set) else set
                }
            )
        }
    }

    private fun previewHint(set: WorkoutSetEntity): String {
        val step = GzclpProgram.nextStep(
            tier = set.tier,
            stage = set.stage,
            weightValue = set.weightValue,
            weightUnit = set.weightUnit,
            completedCleanly = set.completedCleanly,
            amrapReps = set.amrapReps
        )
        return step.message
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
            tier = tier.uppercase(),
            sets = sets,
            reps = reps,
            amrapReps = amrapReps,
            weightValue = weightValue,
            weightUnit = weightUnit,
            rpe = rpe,
            completedCleanly = completedCleanly,
            orderIndex = _uiState.value.draftSets.size,
            stage = 0
        )
        _uiState.update {
            it.copy(
                draftSets = it.draftSets + base.copy(progressionHint = previewHint(base)),
                showAddSetDialog = false
            )
        }
    }

    fun updateSessionNotes(notes: String) {
        _uiState.update { it.copy(sessionNotes = notes) }
    }

    fun saveSession() {
        val state = _uiState.value
        val templateId = state.activeTemplateId ?: return
        if (state.draftSets.isEmpty()) return
        viewModelScope.launch {
            repository.saveSession(
                templateId = templateId,
                templateTitle = state.activeTemplateTitle,
                notes = state.sessionNotes,
                sets = state.draftSets
            )
            refreshReferences()
            val next = repository.nextTemplateId()
            selectTemplateInternal(next)
            _uiState.update {
                it.copy(
                    sessionNotes = "",
                    statusMessage = "✓ Saved ${state.activeTemplateTitle}. Next up: $next."
                )
            }
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            workoutDao.getSessionById(sessionId)?.let { workoutDao.deleteSession(it) }
            refreshReferences()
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

    // ---- Template editing -----------------------------------------------------------

    fun openTemplateEditor() {
        val templateId = _uiState.value.activeTemplateId ?: return
        viewModelScope.launch {
            val template = repository.getTemplate(templateId)
            val exercises = repository.getTemplateExercises(templateId)
            _uiState.update {
                it.copy(
                    showTemplateEditor = true,
                    templateTitleDraft = template?.title ?: templateId,
                    templateExercises = exercises
                )
            }
        }
    }

    fun closeTemplateEditor() = _uiState.update { it.copy(showTemplateEditor = false) }

    fun updateTemplateTitle(title: String) {
        _uiState.update { it.copy(templateTitleDraft = title) }
    }

    fun saveTemplateTitle() {
        val state = _uiState.value
        val templateId = state.activeTemplateId ?: return
        val title = state.templateTitleDraft.trim().ifBlank { templateId }
        viewModelScope.launch {
            repository.saveTemplate(
                WorkoutTemplateEntity(
                    id = templateId,
                    title = title,
                    orderIndex = templateOrder(templateId),
                    updatedAt = System.currentTimeMillis()
                )
            )
            _uiState.update {
                it.copy(
                    activeTemplateTitle = title,
                    statusMessage = "✓ Renamed template to '$title'."
                )
            }
        }
    }

    fun addTemplateExercise(
        name: String,
        tier: String,
        sets: Int,
        reps: Int,
        amrap: Int?,
        weight: Float,
        unit: String
    ) {
        val state = _uiState.value
        val templateId = state.activeTemplateId ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.saveTemplateExercise(
                WorkoutTemplateExerciseEntity(
                    templateId = templateId,
                    exerciseName = name.trim(),
                    tier = tier.uppercase(),
                    sets = sets,
                    reps = reps,
                    amrapReps = amrap,
                    weightValue = weight,
                    weightUnit = unit,
                    orderIndex = state.templateExercises.size
                )
            )
            val exercises = repository.getTemplateExercises(templateId)
            _uiState.update { it.copy(templateExercises = exercises) }
            selectTemplateInternal(templateId)
        }
    }

    fun deleteTemplateExercise(exercise: WorkoutTemplateExerciseEntity) {
        val templateId = _uiState.value.activeTemplateId ?: return
        viewModelScope.launch {
            repository.deleteTemplateExercise(exercise.id)
            val exercises = repository.getTemplateExercises(templateId)
            _uiState.update { it.copy(templateExercises = exercises) }
            selectTemplateInternal(templateId)
        }
    }

    private fun templateOrder(id: String): Int =
        GzclpProgram.ROTATION.indexOf(id).let { if (it < 0) 0 else it }

    class Factory(
        private val workoutDao: WorkoutDao = FodmapBulkApp.container.workoutDao,
        private val dailyMetricsDao: DailyMetricsDao = FodmapBulkApp.container.dailyMetricsDao,
        private val templateDao: WorkoutTemplateDao = FodmapBulkApp.container.workoutTemplateDao,
        private val repository: WorkoutRepository = FodmapBulkApp.container.workoutRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(WorkoutViewModel::class.java)) {
                return WorkoutViewModel(workoutDao, dailyMetricsDao, templateDao, repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
