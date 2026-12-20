package com.fodmapbulk.app.ui.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fodmapbulk.app.data.local.DailyMetricsEntity
import com.fodmapbulk.app.data.local.DailyNutritionAggregate
import com.fodmapbulk.app.data.local.WeightEntryEntity
import com.fodmapbulk.app.data.local.ReintroTrialEntity
import com.fodmapbulk.app.domain.engine.MacroTotals
import com.fodmapbulk.app.domain.engine.PeriodStats
import com.fodmapbulk.app.domain.engine.ProgressPeriod
import com.fodmapbulk.app.domain.engine.ReintroProgram
import com.fodmapbulk.app.domain.engine.ReintroVerdict
import com.fodmapbulk.app.ui.theme.FodmapAmber
import com.fodmapbulk.app.ui.theme.Spacing
import com.fodmapbulk.app.ui.theme.FodmapGreen
import com.fodmapbulk.app.ui.theme.FodmapRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ISO_DATE = Regex("\\d{4}-\\d{2}-\\d{2}")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    viewModel: ProgressViewModel = viewModel(factory = ProgressViewModel.Factory())
) {
    val selectedPeriod by viewModel.selectedPeriod.collectAsState()
    val stats by viewModel.periodStats.collectAsState()
    val target by viewModel.targetMacros.collectAsState()
    val recentWeights by viewModel.recentWeights.collectAsState()
    val chartTotals by viewModel.chartTotals.collectAsState()
    val rolling7DayAvgKg by viewModel.rolling7DayAvgKg.collectAsState()
    val dailyMetricsHistory by viewModel.dailyMetricsHistory.collectAsState()
    val todayTotals by viewModel.todayTotals.collectAsState()
    val reintroTrials by viewModel.reintroTrials.collectAsState()
    val nextWorkout by viewModel.nextWorkout.collectAsState()
    var showNewTrialDialog by remember { mutableStateOf(false) }
    val todayMetrics = dailyMetricsHistory.firstOrNull { it.date == viewModel.today }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Progress",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Weight trend and intake consistency",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            TodayAtAGlanceCard(
                totals = todayTotals,
                targets = MacroTargetsUi(
                    calories = target.calories,
                    protein = target.protein,
                    carbs = target.carbs,
                    fat = target.fat
                ),
                weightKg = todayMetrics?.weightKg ?: recentWeights.lastOrNull()?.weightKg,
                rolling7DayAvgKg = rolling7DayAvgKg,
                gutScore = todayMetrics?.ibsScore,
                nextWorkout = nextWorkout
            )
        }

        item {
            WeightInputCard(onSave = viewModel::saveWeight)
        }

        item {
            MorningCheckInCard(
                rolling7DayAvgKg = rolling7DayAvgKg,
                onSaveCheckIn = viewModel::saveDailyCheckIn
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Reintroduction Tracker",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Three rising doses of one trigger food, scored 24 h later.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = { showNewTrialDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
            }
        }

        if (reintroTrials.isEmpty()) {
            item {
                Text(
                    text = "No trials yet. Start with one FODMAP group, for example Lactose with yogurt.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(reintroTrials, key = { "reintro_${it.id}" }) { trial ->
                ReintroTrialCard(
                    trial = trial,
                    onLogScore = viewModel::logReintroScore,
                    onDelete = { viewModel.deleteReintroTrial(trial) }
                )
            }
        }

        if (dailyMetricsHistory.isNotEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Recent Biometrics & Symptom Check-Ins",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        dailyMetricsHistory.take(5).forEach { m ->
                            Text(
                                text = "${m.date}: ${m.weightKg?.let { "%.1f kg".format(it) } ?: "-"} • IBS ${m.ibsScore}/10 • Wrist ${m.leftWristPain}/10 • Shin ${m.shinSoreness}/10" +
                                    (m.sleepHours?.let { " • Sleep ${"%.1f".format(it)}h" } ?: ""),
                                style = MaterialTheme.typography.bodySmall
                            )
                            m.medicationNote?.let { med ->
                                Text("  Med/Trigger: $med", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Weight trend",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (recentWeights.size >= 2) {
                        WeightLineChart(recentWeights)
                    } else {
                        Text(
                            text = "Save at least two weigh-ins to see the trend.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Last weigh-ins",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        if (recentWeights.isEmpty()) {
            item {
                Text(
                    text = "No weigh-ins yet. Add your first entry above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(recentWeights, key = { it.date }) { entry ->
                WeightRow(entry = entry, onDelete = { viewModel.deleteWeight(entry.date) })
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProgressPeriod.entries.forEach { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { viewModel.selectPeriod(period) },
                        label = { Text(period.displayName) }
                    )
                }
            }
        }

        item {
            SummaryCards(stats = stats, targetCalories = target.calories)
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Macros by day",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    MacroBarChart(chartTotals)
                }
            }
        }
    }
    if (showNewTrialDialog) {
        NewReintroTrialDialog(
            onDismiss = { showNewTrialDialog = false },
            onCreate = { name, group, d1, d2, d3, notes ->
                viewModel.startReintroTrial(name, group, d1, d2, d3, notes)
                showNewTrialDialog = false
            }
        )
    }
}

data class MacroTargetsUi(
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fat: Float
)

@Composable
private fun TodayAtAGlanceCard(
    totals: MacroTotals,
    targets: MacroTargetsUi,
    weightKg: Float?,
    rolling7DayAvgKg: Float?,
    gutScore: Int?,
    nextWorkout: NextWorkout?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Today at a glance",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "Calories",
                    value = "${totals.calories.toInt()}",
                    detail = "of ${targets.calories.toInt()} kcal",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Protein",
                    value = "${totals.protein.toInt()} g",
                    detail = "of ${targets.protein.toInt()} g",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "Carbs",
                    value = "${totals.carbs.toInt()} g",
                    detail = "of ${targets.carbs.toInt()} g",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Fat",
                    value = "${totals.fat.toInt()} g",
                    detail = "of ${targets.fat.toInt()} g",
                    modifier = Modifier.weight(1f)
                )
            }

            LinearProgressIndicator(
                progress = {
                    if (targets.calories > 0f) (totals.calories / targets.calories).coerceIn(0f, 1f) else 0f
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "Morning weight",
                    value = weightKg?.let { "%.1f kg".format(it) } ?: "—",
                    detail = rolling7DayAvgKg?.let { "7d avg %.1f kg".format(it) } ?: "no trend yet",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Gut score",
                    value = gutScore?.let { "$it / 10" } ?: "—",
                    detail = when {
                        gutScore == null -> "check in today"
                        gutScore <= ReintroProgram.TOLERATED_MAX -> "calm"
                        gutScore >= ReintroProgram.REACTION_MIN -> "flare"
                        else -> "mild"
                    },
                    modifier = Modifier.weight(1f),
                    highlight = when {
                        gutScore == null -> null
                        gutScore <= ReintroProgram.TOLERATED_MAX -> FodmapGreen
                        gutScore >= ReintroProgram.REACTION_MIN -> FodmapRed
                        else -> FodmapAmber
                    }
                )
            }

            nextWorkout?.let { workout ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Next workout",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${workout.templateId} · ${workout.title}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    detail: String,
    modifier: Modifier = Modifier,
    highlight: Color? = null
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = highlight ?: MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ReintroTrialCard(
    trial: ReintroTrialEntity,
    onLogScore: (Long, Int, Int?) -> Unit,
    onDelete: () -> Unit
) {
    val progress = ReintroProgram.progress(trial)
    val verdictColor = when (progress.verdict) {
        ReintroVerdict.PASS -> FodmapGreen
        ReintroVerdict.FAIL -> FodmapRed
        ReintroVerdict.INCONCLUSIVE -> FodmapAmber
        ReintroVerdict.PENDING -> MaterialTheme.colorScheme.primary
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trial.triggerName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${trial.fodmapGroup} · started ${trial.startDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = verdictColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = progress.verdict.label,
                        color = verdictColor,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete trial", tint = MaterialTheme.colorScheme.error)
                }
            }

            progress.days.forEach { day ->
                ReintroDayRow(
                    day = day.day,
                    doseGrams = day.doseGrams,
                    score = day.score,
                    isNext = progress.nextDay == day.day,
                    onLogScore = { score -> onLogScore(trial.id, day.day, score) }
                )
            }

            trial.notes?.let { notes ->
                Text(
                    text = notes,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ReintroDayRow(
    day: Int,
    doseGrams: Int,
    score: Int?,
    isNext: Boolean,
    onLogScore: (Int?) -> Unit
) {
    var scoreText by remember(score) { mutableStateOf(score?.toString().orEmpty()) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Day $day · $doseGrams g",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal
            )
            Text(
                text = when {
                    score == null -> if (isNext) "Log tomorrow's score" else "Waiting for previous day"
                    score <= ReintroProgram.TOLERATED_MAX -> "Tolerated"
                    score >= ReintroProgram.REACTION_MIN -> "Clear reaction"
                    else -> "Mild symptoms"
                },
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    score == null -> MaterialTheme.colorScheme.onSurfaceVariant
                    score <= ReintroProgram.TOLERATED_MAX -> FodmapGreen
                    score >= ReintroProgram.REACTION_MIN -> FodmapRed
                    else -> FodmapAmber
                }
            )
        }
        OutlinedTextField(
            value = scoreText,
            onValueChange = {
                scoreText = it.filter(Char::isDigit).take(2)
                onLogScore(scoreText.toIntOrNull()?.coerceIn(0, 10))
            },
            label = { Text("0-10") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.width(96.dp)
        )
    }
}

@Composable
private fun NewReintroTrialDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, Int, Int, Int, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var group by remember { mutableStateOf(ReintroProgram.GROUPS.first()) }
    var day1 by remember { mutableIntStateOf(ReintroProgram.DEFAULT_DOSES[0]) }
    var day2 by remember { mutableIntStateOf(ReintroProgram.DEFAULT_DOSES[1]) }
    var day3 by remember { mutableIntStateOf(ReintroProgram.DEFAULT_DOSES[2]) }
    var notes by remember { mutableStateOf("") }
    val error = ReintroProgram.validateDoses(day1, day2, day3) ?: if (name.isBlank()) "Name the trigger food." else null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Reintroduction Trial") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Trigger food (e.g. Greek yogurt)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("FODMAP group", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = true,
                        onClick = {},
                        label = { Text(group, fontSize = 11.sp) }
                    )
                }
                Text(
                    text = "Group is set from the chips below.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReintroProgram.GROUPS.take(4).forEach { option ->
                        FilterChip(
                            selected = group == option,
                            onClick = { group = option },
                            label = { Text(option, fontSize = 11.sp) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DoseField("Day 1", day1, Modifier.weight(1f)) { day1 = it; if (day2 < it) day2 = it }
                    DoseField("Day 2", day2, Modifier.weight(1f)) { day2 = it; if (day3 < it) day3 = it }
                    DoseField("Day 3", day3, Modifier.weight(1f)) { day3 = it }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = FodmapRed)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = error == null,
                onClick = { onCreate(name, group, day1, day2, day3, notes.ifBlank { null }) }
            ) { Text("Start") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun DoseField(label: String, value: Int, modifier: Modifier = Modifier, onChange: (Int) -> Unit) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it.filter(Char::isDigit).take(3)
            text.toIntOrNull()?.let(onChange)
        },
        label = { Text(label, fontSize = 11.sp) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier
    )
}

@Composable
private fun MorningCheckInCard(
    rolling7DayAvgKg: Float?,
    onSaveCheckIn: (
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
    ) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    var dateText by rememberSaveable { mutableStateOf(today) }
    var weightText by rememberSaveable { mutableStateOf("72.8") }
    var ibsScore by rememberSaveable { mutableFloatStateOf(0f) }
    var wristPain by rememberSaveable { mutableFloatStateOf(0f) }
    var shinPain by rememberSaveable { mutableFloatStateOf(0f) }
    var sleepText by rememberSaveable { mutableStateOf("7.5") }
    var bedtimeText by rememberSaveable { mutableStateOf("23:30") }
    var wakeText by rememberSaveable { mutableStateOf("07:00") }
    var medNote by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var savedBanner by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily Morning Check-In",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                rolling7DayAvgKg?.let { avg ->
                    Text(
                        text = "7d Avg: ${"%.2f".format(avg)} kg",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it; savedBanner = false },
                    label = { Text("Date") },
                    modifier = Modifier.weight(1.2f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it; savedBanner = false },
                    label = { Text("Weight (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            Text("IBS Gut Flare-Up Score: ${ibsScore.toInt()} / 10", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Slider(value = ibsScore, onValueChange = { ibsScore = it }, valueRange = 0f..10f, steps = 9)

            Text("Left Wrist TFCC / Rotational Pain: ${wristPain.toInt()} / 10", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Slider(value = wristPain, onValueChange = { wristPain = it }, valueRange = 0f..10f, steps = 9)

            Text("Shin Soreness: ${shinPain.toInt()} / 10", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Slider(value = shinPain, onValueChange = { shinPain = it }, valueRange = 0f..10f, steps = 9)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = sleepText,
                    onValueChange = { sleepText = it },
                    label = { Text("Sleep (h)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = bedtimeText,
                    onValueChange = { bedtimeText = it },
                    label = { Text("Bedtime") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = wakeText,
                    onValueChange = { wakeText = it },
                    label = { Text("Wake") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = medNote,
                onValueChange = { medNote = it },
                label = { Text("Medication / Triggers (e.g. Kalmacol, Calmagas)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Bowel / Appetite / Recovery Notes") },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onSaveCheckIn(
                        dateText.ifBlank { today },
                        weightText.toFloatOrNull(),
                        ibsScore.toInt(),
                        wristPain.toInt(),
                        shinPain.toInt(),
                        sleepText.toFloatOrNull(),
                        bedtimeText,
                        wakeText,
                        medNote,
                        notes
                    )
                    savedBanner = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Morning Check-In")
            }
            if (savedBanner) {
                Text(
                    text = "✓ Morning check-in saved!",
                    color = FodmapGreen,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun WeightInputCard(onSave: (String, Float) -> Unit) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var date by rememberSaveable { mutableStateOf(today) }
    var weightText by rememberSaveable { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    val parsedKg = weightText.replace(',', '.').toFloatOrNull()

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Log weight",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("Weight (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(0.8f)
                )
            }
            if (showError) {
                Text(
                    text = "Enter a date as YYYY-MM-DD and a weight above zero.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Button(
                onClick = {
                    val kg = parsedKg
                    if (ISO_DATE.matches(date) && kg != null && kg > 0f && kg.isFinite()) {
                        onSave(date.trim(), kg)
                        weightText = ""
                        showError = false
                    } else {
                        showError = true
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save weigh-in")
            }
        }
    }
}

@Composable
private fun WeightRow(entry: WeightEntryEntity, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.date, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${formatKg(entry.weightKg)} kg",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete weigh-in",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun SummaryCards(stats: PeriodStats, targetCalories: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard(
                label = "Avg calories",
                value = "${stats.avgCalories.toInt()} kcal",
                caption = if (targetCalories > 0f) "Target ${targetCalories.toInt()} kcal" else "No target set",
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                label = "Days logged",
                value = stats.daysLogged.toString(),
                caption = stats.period.displayName,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard(
                label = "Avg protein",
                value = "${stats.avgProtein.toInt()} g",
                caption = "Target ${stats.target.protein.toInt()} g",
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                label = "Avg carbs",
                value = "${stats.avgCarbs.toInt()} g",
                caption = "Target ${stats.target.carbs.toInt()} g",
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                label = "Avg fat",
                value = "${stats.avgFat.toInt()} g",
                caption = "Target ${stats.target.fat.toInt()} g",
                modifier = Modifier.weight(1f)
            )
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Target adherence",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "${percent(stats.calorieAdherence)} of calorie target",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                LinearProgressIndicator(
                    progress = { stats.calorieAdherence.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f)
                )
                Text(
                    text = "Protein ${percent(stats.proteinAdherence)} · Carbs ${percent(stats.carbsAdherence)} · Fat ${percent(stats.fatAdherence)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WeightLineChart(entries: List<WeightEntryEntity>, modifier: Modifier = Modifier) {
    val model = remember(entries) { buildWeightChartModel(entries) }
    if (model.weights.isEmpty()) {
        Text(
            text = "No weight data",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val lineColor = MaterialTheme.colorScheme.primary
    val dotColor = MaterialTheme.colorScheme.tertiary

    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(
                modifier = Modifier.width(44.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${formatKg(model.maxKg)} kg",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(112.dp))
                Text(
                    text = "${formatKg(model.minKg)} kg",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Canvas(modifier = Modifier
                .weight(1f)
                .height(140.dp)) {
                val left = 4.dp.toPx()
                val right = size.width - 4.dp.toPx()
                val top = 8.dp.toPx()
                val bottom = size.height - 8.dp.toPx()

                drawLine(axisColor, Offset(left, top), Offset(left, bottom), 1.dp.toPx())
                drawLine(axisColor, Offset(left, bottom), Offset(right, bottom), 1.dp.toPx())

                val points = model.fractions.mapIndexed { index, fraction ->
                    val x = if (model.fractions.size == 1) {
                        (left + right) / 2f
                    } else {
                        left + (right - left) * index / (model.fractions.size - 1)
                    }
                    Offset(x, bottom - (bottom - top) * fraction)
                }

                for (index in 1 until points.size) {
                    drawLine(lineColor, points[index - 1], points[index], 2.dp.toPx())
                }
                points.forEach { point ->
                    drawCircle(color = dotColor, radius = 4.dp.toPx(), center = point)
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 44.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(shortDate(model.firstDate), style = MaterialTheme.typography.labelSmall)
            Text(shortDate(model.lastDate), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun MacroBarChart(totals: List<DailyNutritionAggregate>, modifier: Modifier = Modifier) {
    val model = remember(totals) { buildMacroChartModel(totals) }
    if (model.dates.isEmpty()) {
        Text(
            text = "No meals logged for this period.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val macroColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(
                modifier = Modifier.width(44.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${model.maxGrams.toInt()} g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(112.dp))
                Text(
                    text = "0 g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Canvas(modifier = Modifier
                .weight(1f)
                .height(140.dp)) {
                val left = 4.dp.toPx()
                val right = size.width - 4.dp.toPx()
                val top = 8.dp.toPx()
                val bottom = size.height - 8.dp.toPx()
                val plotHeight = bottom - top

                drawLine(axisColor, Offset(left, top), Offset(left, bottom), 1.dp.toPx())
                drawLine(axisColor, Offset(left, bottom), Offset(right, bottom), 1.dp.toPx())

                val groupWidth = (right - left) / model.bars.size
                val barWidth = (groupWidth * 0.66f / 3f).coerceAtLeast(1.dp.toPx())
                model.bars.forEachIndexed { dayIndex, fractions ->
                    val groupCenter = left + groupWidth * (dayIndex + 0.5f)
                    fractions.forEachIndexed { macroIndex, fraction ->
                        val barHeight = plotHeight * fraction
                        val x = groupCenter - barWidth * 1.5f + barWidth * macroIndex
                        drawRect(
                            color = macroColors[macroIndex],
                            topLeft = Offset(x, bottom - barHeight),
                            size = Size(barWidth, barHeight)
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 44.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(shortDate(model.dates.first()), style = MaterialTheme.typography.labelSmall)
            Text(shortDate(model.dates.last()), style = MaterialTheme.typography.labelSmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MacroLegend("Protein", macroColors[0])
            MacroLegend("Carbs", macroColors[1])
            MacroLegend("Fat", macroColors[2])
        }
    }
}

@Composable
private fun MacroLegend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(modifier = Modifier
            .width(8.dp)
            .height(8.dp)) {
            drawCircle(color = color, radius = size.minDimension / 2f)
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

private data class WeightChartModel(
    val weights: List<Float>,
    val fractions: List<Float>,
    val minKg: Float,
    val maxKg: Float,
    val firstDate: String,
    val lastDate: String
)

private fun buildWeightChartModel(entries: List<WeightEntryEntity>): WeightChartModel {
    val sorted = entries.sortedBy { it.date }
    val weights = sorted.map { it.weightKg }
    if (weights.isEmpty()) {
        return WeightChartModel(emptyList(), emptyList(), 0f, 0f, "", "")
    }

    val minKg = weights.min()
    val maxKg = weights.max()
    val span = maxKg - minKg
    val base = if (span > 0.2f) minKg - 0.1f else minKg - 0.5f
    val range = if (span > 0.2f) span + 0.2f else 1f
    val fractions = weights.map { ((it - base) / range).coerceIn(0f, 1f) }

    return WeightChartModel(
        weights = weights,
        fractions = fractions,
        minKg = minKg,
        maxKg = maxKg,
        firstDate = sorted.first().date,
        lastDate = sorted.last().date
    )
}

private data class MacroChartModel(
    val dates: List<String>,
    val bars: List<List<Float>>,
    val maxGrams: Float
)

private fun buildMacroChartModel(totals: List<DailyNutritionAggregate>): MacroChartModel {
    val sorted = totals.sortedBy { it.date }
    val maxGrams = sorted.maxOfOrNull { maxOf(it.protein, it.carbs, it.fat) } ?: 0f
    val scale = if (maxGrams > 0f) maxGrams else 1f
    return MacroChartModel(
        dates = sorted.map { it.date },
        bars = sorted.map { total ->
            listOf(
                (total.protein / scale).coerceIn(0f, 1f),
                (total.carbs / scale).coerceIn(0f, 1f),
                (total.fat / scale).coerceIn(0f, 1f)
            )
        },
        maxGrams = maxGrams
    )
}

private fun formatKg(value: Float): String = String.format(Locale.US, "%.1f", value)

private fun percent(value: Float): String = String.format(Locale.US, "%.0f%%", value * 100f)

private fun shortDate(date: String): String = date.takeLast(5)
