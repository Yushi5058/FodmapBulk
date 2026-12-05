package com.fodmapbulk.app.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fodmapbulk.app.data.local.WorkoutSetEntity
import com.fodmapbulk.app.ui.theme.FodmapAmber
import com.fodmapbulk.app.ui.theme.FodmapGreen
import com.fodmapbulk.app.ui.theme.FodmapRed

@Composable
fun WorkoutScreen(
    viewModel: WorkoutViewModel = viewModel(factory = WorkoutViewModel.Factory())
) {
    val state by viewModel.uiState.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val allSets by viewModel.allSets.collectAsState()
    val leftWristPain by viewModel.leftWristPain.collectAsState()

    val draftTonnageKg = state.draftSets.sumOf { it.volumeKg().toDouble() }.toFloat()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(
                        text = "GZCLP Workout Logger",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Wrist-safe progression & tonnage tracker (kg/lbs auto-conversion)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Joint Safety Guardrail Banner when left wrist pain > 0
        if (leftWristPain > 0) {
            item {
                Surface(
                    color = FodmapAmber.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = FodmapAmber)
                        Column {
                            Text(
                                text = "Joint Safety Guardrail (Left Wrist Pain: $leftWristPain/10)",
                                fontWeight = FontWeight.Bold,
                                color = FodmapAmber,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Keep neutral/V-grip/straps; avoid supination, barbell OHP, and wrist circles.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        // Rest Timer Card
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Rest Timer", fontWeight = FontWeight.Bold)
                        }
                        val mins = state.restSecondsRemaining / 60
                        val secs = state.restSecondsRemaining % 60
                        Text(
                            text = if (state.restSecondsRemaining > 0) "%02d:%02d".format(mins, secs) else "Ready",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (state.restSecondsRemaining > 0) FodmapAmber else FodmapGreen
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(onClick = { viewModel.startRestTimer(90) }, modifier = Modifier.weight(1f)) {
                            Text("90s", fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { viewModel.startRestTimer(120) }, modifier = Modifier.weight(1f)) {
                            Text("2m", fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { viewModel.startRestTimer(180) }, modifier = Modifier.weight(1f)) {
                            Text("3m", fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = viewModel::stopRestTimer, modifier = Modifier.weight(1f)) {
                            Text("Reset", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Template Quick-Load
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.activeTemplateName.contains("Deadlift"),
                    onClick = { viewModel.loadTemplate(true) },
                    label = { Text("Deadlift / OHP Day", fontSize = 11.sp) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = state.activeTemplateName.contains("Squat"),
                    onClick = { viewModel.loadTemplate(false) },
                    label = { Text("Squat / Bench Day", fontSize = 11.sp) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        state.statusMessage?.let { msg ->
            item {
                Surface(
                    color = FodmapGreen.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        color = FodmapGreen,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Active Draft Session Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = state.activeTemplateName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Session Tonnage: ${draftTonnageKg.toInt()} kg",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                OutlinedButton(onClick = viewModel::openAddSetDialog) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Exercise", fontSize = 11.sp)
                }
            }
        }

        itemsIndexed(state.draftSets) { index, set ->
            DraftSetCard(
                set = set,
                onWeightChange = { w, u -> viewModel.updateDraftSetWeight(index, w, u) },
                onAmrapChange = { a -> viewModel.updateDraftSetAmrap(index, a) },
                onToggleClean = { viewModel.toggleDraftSetClean(index) },
                onDelete = { viewModel.removeDraftSet(index) }
            )
        }

        item {
            OutlinedTextField(
                value = state.sessionNotes,
                onValueChange = viewModel::updateSessionNotes,
                label = { Text("Session Notes (straps used, energy, joint feel)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = viewModel::saveSession,
                enabled = state.draftSets.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Workout Session (${draftTonnageKg.toInt()} kg)")
            }
        }

        // Session History
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Recent Sessions (${sessions.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(sessions, key = { it.id }) { session ->
            val sessionSets = allSets.filter { it.sessionId == session.id }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(session.templateName, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${session.date} • Tonnage: ${session.totalTonnageKg.toInt()} kg",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { viewModel.deleteSession(session) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Session", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    sessionSets.forEach { s ->
                        Text(
                            text = "[${s.tier}] ${s.exerciseName}: ${s.sets}x${s.reps}${if (s.amrapReps != null) "(${s.amrapReps})" else ""} @ ${s.weightValue} ${s.weightUnit} (${s.volumeKg().toInt()} kg)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        s.progressionHint?.let { hint ->
                            Text(
                                text = "  ↳ $hint",
                                style = MaterialTheme.typography.labelSmall,
                                color = FodmapGreen
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (state.showAddSetDialog) {
        AddExerciseDialog(
            onDismiss = viewModel::closeAddSetDialog,
            onAdd = viewModel::addCustomDraftSet
        )
    }
}

@Composable
private fun DraftSetCard(
    set: WorkoutSetEntity,
    onWeightChange: (Float, String) -> Unit,
    onAmrapChange: (Int?) -> Unit,
    onToggleClean: () -> Unit,
    onDelete: () -> Unit
) {
    var weightText by remember(set.weightValue) { mutableStateOf(set.weightValue.toString()) }
    var amrapText by remember(set.amrapReps) { mutableStateOf(set.amrapReps?.toString().orEmpty()) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "[${set.tier}] ${set.exerciseName}",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Scheme: ${set.sets}x${set.reps} • Volume: ${set.volumeKg().toInt()} kg",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = {
                        weightText = it
                        it.toFloatOrNull()?.let { w -> onWeightChange(w, set.weightUnit) }
                    },
                    label = { Text("Load (${set.weightUnit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                FilterChip(
                    selected = set.weightUnit == "kg",
                    onClick = {
                        val nextUnit = if (set.weightUnit == "kg") "lbs" else "kg"
                        onWeightChange(set.weightValue, nextUnit)
                    },
                    label = { Text(set.weightUnit) }
                )
                OutlinedTextField(
                    value = amrapText,
                    onValueChange = {
                        amrapText = it
                        onAmrapChange(it.toIntOrNull())
                    },
                    label = { Text("AMRAP") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.8f),
                    singleLine = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (set.completedCleanly) "Completed cleanly ✓" else "Missed target reps",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (set.completedCleanly) FodmapGreen else FodmapRed,
                    fontWeight = FontWeight.Bold
                )
                Switch(
                    checked = set.completedCleanly,
                    onCheckedChange = { onToggleClean() }
                )
            }

            set.progressionHint?.let { hint ->
                Text(
                    text = "Next: $hint",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun AddExerciseDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, Int, Int, Int?, Float, String, Float?, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var tier by remember { mutableStateOf("T3") }
    var setsText by remember { mutableStateOf("3") }
    var repsText by remember { mutableStateOf("15") }
    var amrapText by remember { mutableStateOf("18") }
    var weightText by remember { mutableStateOf("40") }
    var unit by remember { mutableStateOf("kg") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add GZCLP Exercise", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Exercise Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("T1", "T2", "T3").forEach { t ->
                        FilterChip(
                            selected = tier == t,
                            onClick = { tier = t },
                            label = { Text(t) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = setsText,
                        onValueChange = { setsText = it },
                        label = { Text("Sets") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = repsText,
                        onValueChange = { repsText = it },
                        label = { Text("Reps") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = amrapText,
                        onValueChange = { amrapText = it },
                        label = { Text("AMRAP") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text("Weight") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = unit == "kg",
                        onClick = { unit = if (unit == "kg") "lbs" else "kg" },
                        label = { Text(unit) }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onAdd(
                            name,
                            tier,
                            setsText.toIntOrNull() ?: 3,
                            repsText.toIntOrNull() ?: 10,
                            amrapText.toIntOrNull(),
                            weightText.toFloatOrNull() ?: 20f,
                            unit,
                            8.0f,
                            true
                        )
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
