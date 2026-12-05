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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fodmapbulk.app.data.local.DailyMetricsEntity
import com.fodmapbulk.app.data.local.DailyNutritionAggregate
import com.fodmapbulk.app.data.local.WeightEntryEntity
import com.fodmapbulk.app.domain.engine.PeriodStats
import com.fodmapbulk.app.domain.engine.ProgressPeriod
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
            WeightInputCard(onSave = viewModel::saveWeight)
        }

        item {
            MorningCheckInCard(
                rolling7DayAvgKg = rolling7DayAvgKg,
                onSaveCheckIn = viewModel::saveDailyCheckIn
            )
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
                    color = Color(0xFF2E7D32),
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
