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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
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
import com.fodmapbulk.app.data.local.WorkoutSessionEntity
import com.fodmapbulk.app.data.local.WorkoutSetEntity
import com.fodmapbulk.app.data.local.WorkoutTemplateEntity
import com.fodmapbulk.app.data.local.WorkoutTemplateExerciseEntity
import com.fodmapbulk.app.data.repository.PreviousPerformance
import com.fodmapbulk.app.domain.engine.GzclpProgram
import com.fodmapbulk.app.ui.theme.FodmapAmber
import com.fodmapbulk.app.ui.theme.FodmapGreen
import com.fodmapbulk.app.ui.theme.FodmapRed

@Composable
fun WorkoutScreen(
    onBack: () -> Unit = {},
    viewModel: WorkoutViewModel = viewModel(factory = WorkoutViewModel.Factory())
) {
    val state by viewModel.uiState.collectAsState()
    val templates by viewModel.templates.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val allSets by viewModel.allSets.collectAsState()
    val leftWristPain by viewModel.leftWristPain.collectAsState()

    val draftTonnageKg = state.draftSets.sumOf { it.volumeKg().toDouble() }.toFloat()
    val titleById = templates.associate { it.id to it.title }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(
                        text = "GZCLP Workout Logger",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "A1 / B1 / A2 / B2 · editable templates, auto progression, PR tracking",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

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

        // Next workout suggestion
        item {
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Next GZCLP workout",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${state.nextTemplateId} · ${titleById[state.nextTemplateId] ?: state.nextTemplateId}",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    TextButton(onClick = { viewModel.selectTemplate(state.nextTemplateId) }) {
                        Text("Load")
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
                        OutlinedButton(onClick = { viewModel.startRestTimer(180) }, modifier = Modifier.weight(1f)) {
                            Text("T1 3m", fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { viewModel.startRestTimer(120) }, modifier = Modifier.weight(1f)) {
                            Text("T2 2m", fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { viewModel.startRestTimer(90) }, modifier = Modifier.weight(1f)) {
                            Text("T3 90s", fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = viewModel::stopRestTimer, modifier = Modifier.weight(1f)) {
                            Text("Reset", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Template selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Template", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    TextButton(onClick = viewModel::openTemplateEditor) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit template", fontSize = 12.sp)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val shown = if (templates.isEmpty()) {
                        GzclpProgram.ROTATION.map { WorkoutTemplateEntity(it, it, GzclpProgram.ROTATION.indexOf(it)) }
                    } else {
                        templates
                    }
                    shown.forEach { template ->
                        FilterChip(
                            selected = state.activeTemplateId == template.id,
                            onClick = { viewModel.selectTemplate(template.id) },
                            label = { Text(template.id, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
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

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.activeTemplateTitle.ifBlank { "Loading…" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Session tonnage: ${draftTonnageKg.toInt()} kg",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                OutlinedButton(onClick = viewModel::openAddSetDialog) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Exercise", fontSize = 11.sp)
                }
            }
        }

        itemsIndexed(state.draftSets) { index, set ->
            DraftSetCard(
                set = set,
                previous = state.previous[set.exerciseName],
                onWeightChange = { w, u -> viewModel.updateDraftSetWeight(index, w, u) },
                onSchemeChange = { s, r, a -> viewModel.updateDraftSetScheme(index, s, r, a) },
                onAmrapChange = { a -> viewModel.updateDraftSetAmrap(index, a) },
                onToggleClean = { viewModel.toggleDraftSetClean(index) },
                onDelete = { viewModel.removeDraftSet(index) }
            )
        }

        item {
            OutlinedTextField(
                value = state.sessionNotes,
                onValueChange = viewModel::updateSessionNotes,
                label = { Text("Session notes (straps, energy, joint feel)") },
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
                Text("Save Session (${draftTonnageKg.toInt()} kg)")
            }
        }

        // Personal records
        if (state.prs.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text("Personal Records", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.prs.take(8).forEach { pr ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "[${pr.tier}] ${pr.exerciseName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Best ${"%.1f".format(pr.bestWeightKg)} kg · AMRAP ${pr.bestAmrapReps} · ${pr.date}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "e1RM ${pr.estimated1RmKg.toInt()} kg",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "History (${sessions.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(sessions, key = { it.id }) { session ->
            val sessionSets = allSets.filter { it.sessionId == session.id }
            SessionCard(
                session = session,
                sets = sessionSets,
                title = titleById[session.templateName] ?: session.templateName,
                onDelete = { viewModel.deleteSession(session.id) }
            )
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (state.showAddSetDialog) {
        AddExerciseDialog(
            onDismiss = viewModel::closeAddSetDialog,
            onAdd = viewModel::addCustomDraftSet
        )
    }

    if (state.showTemplateEditor) {
        TemplateEditorDialog(
            title = state.templateTitleDraft,
            exercises = state.templateExercises,
            onTitleChange = viewModel::updateTemplateTitle,
            onSaveTitle = viewModel::saveTemplateTitle,
            onAddExercise = viewModel::addTemplateExercise,
            onDeleteExercise = viewModel::deleteTemplateExercise,
            onDismiss = viewModel::closeTemplateEditor
        )
    }
}

@Composable
private fun DraftSetCard(
    set: WorkoutSetEntity,
    previous: PreviousPerformance?,
    onWeightChange: (Float, String) -> Unit,
    onSchemeChange: (Int, Int, Int?) -> Unit,
    onAmrapChange: (Int?) -> Unit,
    onToggleClean: () -> Unit,
    onDelete: () -> Unit
) {
    var weightText by remember(set.weightValue) { mutableStateOf(trimNumber(set.weightValue)) }
    var setsText by remember(set.sets) { mutableStateOf(set.sets.toString()) }
    var repsText by remember(set.reps) { mutableStateOf(set.reps.toString()) }
    var amrapText by remember(set.amrapReps) { mutableStateOf(set.amrapReps?.toString().orEmpty()) }
    val showAmrap = set.tier == GzclpProgram.T1 || set.tier == GzclpProgram.T3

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
                        text = "Stage ${set.stage + 1} · ${GzclpProgram.schemeFor(set.tier, set.stage).label} · ${set.volumeKg().toInt()} kg volume",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove from session", tint = MaterialTheme.colorScheme.error)
                }
            }

            if (previous != null) {
                Text(
                    text = "Last ${previous.date}: ${previous.schemeLabel} @ ${trimNumber(previous.weightValue)} ${previous.weightUnit}" +
                        (previous.amrapReps?.let { " · AMRAP $it" } ?: "") +
                        if (previous.completedCleanly) "" else " · missed",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (previous.completedCleanly) MaterialTheme.colorScheme.primary else FodmapAmber
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = setsText,
                    onValueChange = {
                        setsText = it.filter(Char::isDigit).take(2)
                        val s = setsText.toIntOrNull() ?: set.sets
                        onSchemeChange(s, repsText.toIntOrNull() ?: set.reps, amrapText.toIntOrNull())
                    },
                    label = { Text("Sets") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.7f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = repsText,
                    onValueChange = {
                        repsText = it.filter(Char::isDigit).take(2)
                        val r = repsText.toIntOrNull() ?: set.reps
                        onSchemeChange(setsText.toIntOrNull() ?: set.sets, r, amrapText.toIntOrNull())
                    },
                    label = { Text("Reps") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.7f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = {
                        weightText = it.filter { ch -> ch.isDigit() || ch == '.' }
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
            }

            if (showAmrap) {
                OutlinedTextField(
                    value = amrapText,
                    onValueChange = {
                        amrapText = it.filter(Char::isDigit).take(2)
                        onAmrapChange(amrapText.toIntOrNull())
                    },
                    label = { Text("Actual reps on the last set (AMRAP)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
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
                Switch(checked = set.completedCleanly, onCheckedChange = { onToggleClean() })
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
private fun SessionCard(
    session: WorkoutSessionEntity,
    sets: List<WorkoutSetEntity>,
    title: String,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${session.date} • ${session.totalTonnageKg.toInt()} kg tonnage · ${sets.size} lifts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete session", tint = MaterialTheme.colorScheme.error)
                }
            }
            session.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                Text(notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            sets.forEach { set ->
                Text(
                    text = "[${set.tier}] ${set.exerciseName}: ${set.sets}x${set.reps}" +
                        (set.amrapReps?.let { " (AMRAP $it)" } ?: "") +
                        " @ ${trimNumber(set.weightValue)} ${set.weightUnit}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun TemplateEditorDialog(
    title: String,
    exercises: List<WorkoutTemplateExerciseEntity>,
    onTitleChange: (String) -> Unit,
    onSaveTitle: () -> Unit,
    onAddExercise: (String, String, Int, Int, Int?, Float, String) -> Unit,
    onDeleteExercise: (WorkoutTemplateExerciseEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var tier by remember { mutableStateOf("T3") }
    var setsText by remember { mutableStateOf("3") }
    var repsText by remember { mutableStateOf("15") }
    var amrapText by remember { mutableStateOf("25") }
    var weightText by remember { mutableStateOf("40") }
    var unit by remember { mutableStateOf("kg") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit GZCLP Template", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = onTitleChange,
                        label = { Text("Template title") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Button(onClick = onSaveTitle) { Text("Rename") }
                }

                Text("Exercises (${exercises.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                exercises.forEach { exercise ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "[${exercise.tier}] ${exercise.exerciseName}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${exercise.sets}x${exercise.reps} @ ${trimNumber(exercise.weightValue)} ${exercise.weightUnit}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteExercise(exercise) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete exercise", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                Text("Add exercise", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Exercise name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("T1", "T2", "T3").forEach { option ->
                        FilterChip(
                            selected = tier == option,
                            onClick = { tier = option },
                            label = { Text(option) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = setsText,
                        onValueChange = { setsText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Sets") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = repsText,
                        onValueChange = { repsText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Reps") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = amrapText,
                        onValueChange = { amrapText = it.filter(Char::isDigit).take(2) },
                        label = { Text("AMRAP") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Starting load") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    FilterChip(
                        selected = unit == "kg",
                        onClick = { unit = if (unit == "kg") "lbs" else "kg" },
                        label = { Text(unit) }
                    )
                }
                OutlinedButton(
                    onClick = {
                        onAddExercise(
                            name,
                            tier,
                            setsText.toIntOrNull() ?: 3,
                            repsText.toIntOrNull() ?: 10,
                            amrapText.toIntOrNull(),
                            weightText.toFloatOrNull() ?: 20f,
                            unit
                        )
                        name = ""
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add to template")
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } }
    )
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
        title = { Text("Add Exercise to Session", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Exercise name") },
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
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun trimNumber(value: Float): String =
    if (value == value.toInt().toFloat()) value.toInt().toString() else "%.1f".format(value)
