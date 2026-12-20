package com.fodmapbulk.app.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.data.local.DailyMetricsDao
import com.fodmapbulk.app.data.local.DayPlanDao
import com.fodmapbulk.app.data.local.ReintroTrialEntity
import com.fodmapbulk.app.data.local.DailyMetricsEntity
import com.fodmapbulk.app.data.local.DailyNutritionAggregate
import com.fodmapbulk.app.data.local.UserSettingsDao
import com.fodmapbulk.app.data.local.UserSettingsEntity
import com.fodmapbulk.app.data.local.WeightEntryEntity
import com.fodmapbulk.app.data.repository.ProgressRepository
import com.fodmapbulk.app.data.repository.ReintroRepository
import com.fodmapbulk.app.data.repository.WorkoutRepository
import com.fodmapbulk.app.domain.engine.MacroTotals
import com.fodmapbulk.app.domain.engine.ReintroProgram
import com.fodmapbulk.app.domain.engine.NutritionTarget
import com.fodmapbulk.app.domain.engine.PeriodStats
import com.fodmapbulk.app.domain.engine.ProgressPeriod
import com.fodmapbulk.app.domain.engine.ProgressStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val RECENT_WEIGH_IN_LIMIT = 8

data class NextWorkout(val templateId: String, val title: String)

class ProgressViewModel(
    private val repository: ProgressRepository,
    settingsDao: UserSettingsDao,
    private val dailyMetricsDao: DailyMetricsDao = FodmapBulkApp.container.dailyMetricsDao,
    dayPlanDao: DayPlanDao = FodmapBulkApp.container.dayPlanDao,
    private val reintroRepository: ReintroRepository = FodmapBulkApp.container.reintroRepository,
    private val workoutRepository: WorkoutRepository = FodmapBulkApp.container.workoutRepository
) : ViewModel() {


    val today: String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    /** Today's diary macros, from the same table the Plan tab writes to. */
    val todayTotals: StateFlow<MacroTotals> = dayPlanDao.getMealsForDate(today)
        .map { meals ->
            MacroTotals(
                calories = meals.sumOf { it.calories.toDouble() }.toFloat(),
                protein = meals.sumOf { it.protein.toDouble() }.toFloat(),
                carbs = meals.sumOf { it.carbs.toDouble() }.toFloat(),
                fat = meals.sumOf { it.fat.toDouble() }.toFloat()
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MacroTotals()
        )

    val reintroTrials: StateFlow<List<ReintroTrialEntity>> = reintroRepository.observeTrials()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _nextWorkout = MutableStateFlow<NextWorkout?>(null)
    val nextWorkout: StateFlow<NextWorkout?> = _nextWorkout.asStateFlow()

    init {
        viewModelScope.launch {
            val templateId = workoutRepository.nextTemplateId()
            val title = workoutRepository.getTemplate(templateId)?.title ?: templateId
            _nextWorkout.value = NextWorkout(templateId, title)
        }
    }

    fun startReintroTrial(
        triggerName: String,
        fodmapGroup: String,
        day1: Int,
        day2: Int,
        day3: Int,
        notes: String?
    ) {
        viewModelScope.launch {
            runCatching {
                reintroRepository.startTrial(triggerName, fodmapGroup, day1, day2, day3, notes)
            }
        }
    }

    fun logReintroScore(trialId: Long, day: Int, score: Int?) {
        viewModelScope.launch { reintroRepository.logDayScore(trialId, day, score) }
    }

    fun deleteReintroTrial(trial: ReintroTrialEntity) {
        viewModelScope.launch { reintroRepository.deleteTrial(trial) }
    }

    fun suggestNextDose(previousDose: Int): Int = ReintroProgram.suggestNextDose(previousDose)

    private val _selectedPeriod = MutableStateFlow(ProgressPeriod.WEEK)
    val selectedPeriod: StateFlow<ProgressPeriod> = _selectedPeriod.asStateFlow()

    val dailyTotals: StateFlow<List<DailyNutritionAggregate>> =
        repository.dailyTotals.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val weights: StateFlow<List<WeightEntryEntity>> =
        repository.weights.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val targetMacros: StateFlow<NutritionTarget> =
        settingsDao.getSettingsFlow()
            .map { settings -> (settings ?: UserSettingsEntity.default()).toNutritionTarget() }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = UserSettingsEntity.default().toNutritionTarget()
            )

    val periodStats: StateFlow<PeriodStats> =
        combine(selectedPeriod, dailyTotals, targetMacros) { period, totals, target ->
            ProgressStats.statsFor(totals, period, target)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProgressStats.statsFor(
                emptyList(),
                ProgressPeriod.WEEK,
                UserSettingsEntity.default().toNutritionTarget()
            )
        )

    val chartTotals: StateFlow<List<DailyNutritionAggregate>> =
        combine(dailyTotals, selectedPeriod) { totals, period ->
            ProgressStats.window(totals, period)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val recentWeights: StateFlow<List<WeightEntryEntity>> =
        weights.map { entries -> entries.takeLast(RECENT_WEIGH_IN_LIMIT) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    val rolling7DayAvgKg: StateFlow<Float?> =
        weights.map { entries ->
            val last7 = entries.takeLast(7)
            if (last7.isEmpty()) null else last7.map { it.weightKg }.average().toFloat()
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val dailyMetricsHistory: StateFlow<List<DailyMetricsEntity>> =
        dailyMetricsDao.observeAll()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    fun saveDailyCheckIn(
        date: String,
        weightKg: Float?,
        ibsScore: Int,
        leftWristPain: Int,
        shinSoreness: Int,
        sleepHours: Float?,
        bedtime: String?,
        wakeTime: String?,
        medicationNote: String?,
        notes: String?
    ) {
        viewModelScope.launch {
            dailyMetricsDao.upsert(
                DailyMetricsEntity(
                    date = date,
                    weightKg = weightKg,
                    ibsScore = ibsScore.coerceIn(0, 10),
                    leftWristPain = leftWristPain.coerceIn(0, 10),
                    shinSoreness = shinSoreness.coerceIn(0, 10),
                    sleepHours = sleepHours,
                    bedtime = bedtime?.trim()?.ifBlank { null },
                    wakeTime = wakeTime?.trim()?.ifBlank { null },
                    medicationNote = medicationNote?.trim()?.ifBlank { null },
                    notes = notes?.trim()?.ifBlank { null }
                )
            )
            if (weightKg != null) {
                repository.saveWeight(date, weightKg)
            }
        }
    }

    fun selectPeriod(period: ProgressPeriod) {
        _selectedPeriod.value = period
    }

    fun saveWeight(date: String, kg: Float) {
        viewModelScope.launch {
            repository.saveWeight(date, kg)
        }
    }

    fun deleteWeight(date: String) {
        viewModelScope.launch {
            repository.deleteWeight(date)
        }
    }

    class Factory(
        private val repository: ProgressRepository = FodmapBulkApp.container.progressRepository,
        private val settingsDao: UserSettingsDao = FodmapBulkApp.container.userSettingsDao,
        private val dayPlanDao: DayPlanDao = FodmapBulkApp.container.dayPlanDao,
        private val reintroRepository: ReintroRepository = FodmapBulkApp.container.reintroRepository,
        private val workoutRepository: WorkoutRepository = FodmapBulkApp.container.workoutRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ProgressViewModel::class.java)) {
                return ProgressViewModel(
                    repository,
                    settingsDao,
                    FodmapBulkApp.container.dailyMetricsDao,
                    dayPlanDao,
                    reintroRepository,
                    workoutRepository
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}

private fun UserSettingsEntity.toNutritionTarget(): NutritionTarget = NutritionTarget(
    calories = getEffectiveTargetCalories().toFloat(),
    protein = getEffectiveTargetProtein().toFloat(),
    carbs = getEffectiveTargetCarbs().toFloat(),
    fat = getEffectiveTargetFat().toFloat()
)
