package com.fodmapbulk.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.data.repository.DataPortabilityManager
import com.fodmapbulk.app.ui.theme.FodmapGreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(FodmapBulkApp.container.userSettingsDao)
    )
) {
    val settings by viewModel.settings.collectAsState()
    val saveMessage by viewModel.saveMessage.collectAsState()

    // Profile is a read-only summary until the user explicitly enters edit mode.
    var isEditing by remember { mutableStateOf(false) }
    var ageText by remember(settings.age) { mutableStateOf(settings.age.toString()) }
    var gender by remember(settings.gender) { mutableStateOf(settings.gender) }
    var heightText by remember(settings.heightCm) { mutableStateOf(settings.heightCm.toInt().toString()) }
    var weightText by remember(settings.weightKg) { mutableStateOf(settings.weightKg.toInt().toString()) }
    var activityLevel by remember(settings.activityLevel) { mutableStateOf(settings.activityLevel) }
    var goal by remember(settings.goal) { mutableStateOf(settings.goal) }
    var surplusText by remember(settings.surplusCalories) { mutableStateOf(settings.surplusCalories.toString()) }
    var numberOfMeals by remember(settings.numberOfMeals) { mutableIntStateOf(settings.numberOfMeals) }
    var themeMode by remember(settings.themeMode) { mutableStateOf(settings.themeMode) }
    var currency by remember(settings.currency) { mutableStateOf(settings.currency) }
    var units by remember(settings.units) { mutableStateOf(settings.units) }
    var notificationsEnabled by remember(settings.notificationsEnabled) { mutableStateOf(settings.notificationsEnabled) }
    var spacingHours by remember(settings.mealSpacingAlertHours) { mutableIntStateOf(settings.mealSpacingAlertHours) }
    var targetCaloriesText by remember(settings.customTargetCalories) { mutableStateOf(settings.customTargetCalories.toString()) }
    var targetProteinText by remember(settings.customTargetProtein) { mutableStateOf(settings.customTargetProtein.toString()) }
    var targetCarbsText by remember(settings.customTargetCarbs) { mutableStateOf(settings.customTargetCarbs.toString()) }
    var targetFatText by remember(settings.customTargetFat) { mutableStateOf(settings.customTargetFat.toString()) }

    var activityExpanded by remember { mutableStateOf(false) }
    var goalExpanded by remember { mutableStateOf(false) }

    val age = ageText.toIntOrNull() ?: settings.age
    val height = heightText.toFloatOrNull() ?: settings.heightCm
    val weight = weightText.toFloatOrNull() ?: settings.weightKg
    val surplus = surplusText.toIntOrNull() ?: settings.surplusCalories

    val bmr = if (gender.equals("male", ignoreCase = true)) {
        (10f * weight) + (6.25f * height) - (5f * age) + 5f
    } else {
        (10f * weight) + (6.25f * height) - (5f * age) - 161f
    }

    val mult = when (activityLevel.lowercase()) {
        "sedentary" -> 1.2f
        "light" -> 1.375f
        "moderate" -> 1.55f
        "heavy" -> 1.725f
        "athlete" -> 1.9f
        else -> 1.55f
    }
    val tdee = (bmr * mult).toInt()
    val autoTargetCalories = when (goal.lowercase()) {
        "maintenance" -> tdee
        "lean_bulk" -> tdee + surplus
        "aggressive_bulk" -> tdee + 500
        "cut" -> (tdee - 400).coerceAtLeast(1400)
        else -> tdee + surplus
    }
    val targetCalories = targetCaloriesText.toIntOrNull() ?: settings.customTargetCalories
    val targetProtein = targetProteinText.toIntOrNull() ?: settings.customTargetProtein
    val targetCarbs = targetCarbsText.toIntOrNull() ?: settings.customTargetCarbs
    val targetFat = targetFatText.toIntOrNull() ?: settings.customTargetFat

    fun saveProfile() {
        viewModel.updateProfileAndTdee(
            age = age,
            gender = gender,
            heightCm = height,
            weightKg = weight,
            activityLevel = activityLevel,
            goal = goal,
            surplusCalories = surplus,
            numberOfMeals = numberOfMeals,
            themeMode = themeMode,
            currency = currency,
            units = units,
            notificationsEnabled = notificationsEnabled,
            mealSpacingAlertHours = spacingHours,
            targetCalories = targetCalories,
            targetProtein = targetProtein,
            targetCarbs = targetCarbs,
            targetFat = targetFat
        )
        isEditing = false
        activityExpanded = false
        goalExpanded = false
    }

    fun cancelEditing() {
        ageText = settings.age.toString()
        gender = settings.gender
        heightText = settings.heightCm.toInt().toString()
        weightText = settings.weightKg.toInt().toString()
        activityLevel = settings.activityLevel
        goal = settings.goal
        surplusText = settings.surplusCalories.toString()
        numberOfMeals = settings.numberOfMeals
        themeMode = settings.themeMode
        currency = settings.currency
        units = settings.units
        notificationsEnabled = settings.notificationsEnabled
        spacingHours = settings.mealSpacingAlertHours
        targetCaloriesText = settings.customTargetCalories.toString()
        targetProteinText = settings.customTargetProtein.toString()
        targetCarbsText = settings.customTargetCarbs.toString()
        targetFatText = settings.customTargetFat.toString()
        activityExpanded = false
        goalExpanded = false
        isEditing = false
        viewModel.clearMessage()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Profile",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isEditing) "Edit your metrics and preferences, then Save." else "Read-only summary. Tap Edit to make changes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isEditing) {
                    TextButton(onClick = { cancelEditing() }) { Text("Cancel") }
                    Button(onClick = { saveProfile() }) { Text("Save") }
                } else {
                    Button(onClick = { isEditing = true }) { Text("Edit") }
                }
            }
        }

        saveMessage?.let { msg ->
            item {
                Surface(
                    color = FodmapGreen.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        color = FodmapGreen,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Your Profile: body metrics, quick weight update, always-visible TDEE/macro summary.
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Your Profile",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    // Compact weight quick entry; full weight history lives in the Progress tab.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { weightText = it },
                            label = { Text("Weight (kg)") },
                            enabled = isEditing,
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                viewModel.updateProfileAndTdee(
                                    age = settings.age,
                                    gender = settings.gender,
                                    heightCm = settings.heightCm,
                                    weightKg = weight,
                                    activityLevel = settings.activityLevel,
                                    goal = settings.goal,
                                    surplusCalories = settings.surplusCalories,
                                    numberOfMeals = settings.numberOfMeals
                                )
                            },
                            enabled = isEditing && weightText.toFloatOrNull() != null
                        ) { Text("Update Weight") }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = gender.equals("male", ignoreCase = true),
                            onClick = { gender = "male" },
                            enabled = isEditing,
                            label = { Text("Male") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = gender.equals("female", ignoreCase = true),
                            onClick = { gender = "female" },
                            enabled = isEditing,
                            label = { Text("Female") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { ageText = it },
                            label = { Text("Age (yrs)") },
                            enabled = isEditing,
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { heightText = it },
                            label = { Text("Height (cm)") },
                            enabled = isEditing,
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    ExposedDropdownMenuBox(
                        expanded = activityExpanded && isEditing,
                        onExpandedChange = { if (isEditing) activityExpanded = !activityExpanded }
                    ) {
                        OutlinedTextField(
                            value = activityLevel.replaceFirstChar { it.uppercase() },
                            onValueChange = {},
                            readOnly = true,
                            enabled = isEditing,
                            label = { Text("Activity Level") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = activityExpanded && isEditing) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = activityExpanded && isEditing,
                            onDismissRequest = { activityExpanded = false }
                        ) {
                            listOf(
                                "sedentary" to "Sedentary (desk job, 1.2x)",
                                "light" to "Light Exercise (1-2 days/wk, 1.375x)",
                                "moderate" to "Moderate Exercise (3-5 days/wk, 1.55x)",
                                "heavy" to "Heavy Exercise (6-7 days/wk, 1.725x)",
                                "athlete" to "Athlete (physical labor, 1.9x)"
                            ).forEach { (key, display) ->
                                DropdownMenuItem(
                                    text = { Text(display) },
                                    enabled = isEditing,
                                    onClick = {
                                        activityLevel = key
                                        activityExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = goalExpanded && isEditing,
                        onExpandedChange = { if (isEditing) goalExpanded = !goalExpanded }
                    ) {
                        OutlinedTextField(
                            value = when (goal.lowercase()) {
                                "lean_bulk" -> "Lean Bulk (+300 kcal surplus)"
                                "aggressive_bulk" -> "Aggressive Bulk (+500 kcal surplus)"
                                "maintenance" -> "Maintenance (TDEE)"
                                "cut" -> "Cut (-400 kcal deficit)"
                                else -> "Lean Bulk"
                            },
                            onValueChange = {},
                            readOnly = true,
                            enabled = isEditing,
                            label = { Text("Fitness Goal") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = goalExpanded && isEditing) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = goalExpanded && isEditing,
                            onDismissRequest = { goalExpanded = false }
                        ) {
                            listOf(
                                "lean_bulk" to "Lean Bulk (+300 kcal surplus)",
                                "aggressive_bulk" to "Aggressive Bulk (+500 kcal surplus)",
                                "maintenance" to "Maintenance (TDEE)",
                                "cut" to "Cut (-400 kcal deficit)"
                            ).forEach { (key, display) ->
                                DropdownMenuItem(
                                    text = { Text(display) },
                                    enabled = isEditing,
                                    onClick = {
                                        goal = key
                                        goalExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Text(
                        text = "Number of Daily Meals: $numberOfMeals meals",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(3, 4, 5, 6).forEach { num ->
                            FilterChip(
                                selected = numberOfMeals == num,
                                onClick = { numberOfMeals = num },
                                enabled = isEditing,
                                label = { Text("$num Meals") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text(
                        text = "Daily Macro Targets",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = targetCaloriesText,
                            onValueChange = { targetCaloriesText = it },
                            label = { Text("kcal") },
                            enabled = isEditing,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = targetProteinText,
                            onValueChange = { targetProteinText = it },
                            label = { Text("Protein g") },
                            enabled = isEditing,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = targetCarbsText,
                            onValueChange = { targetCarbsText = it },
                            label = { Text("Carbs g") },
                            enabled = isEditing,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = targetFatText,
                            onValueChange = { targetFatText = it },
                            label = { Text("Fat g") },
                            enabled = isEditing,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    Text(
                        text = "TDEE-based suggestion: $autoTargetCalories kcal. Manual targets above drive the diary.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("BMR (Mifflin-St Jeor):", fontWeight = FontWeight.SemiBold)
                                Text("${bmr.toInt()} kcal")
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Maintenance TDEE:", fontWeight = FontWeight.SemiBold)
                                Text("$tdee kcal")
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Daily Targets:", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                Text("$targetCalories kcal", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Macro Split: ${targetProtein}g Protein • ${targetCarbs}g Carbs • ${targetFat}g Fat",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (isEditing) {
                        Button(onClick = { saveProfile() }, modifier = Modifier.fillMaxWidth()) {
                            Text("Save Profile & Settings")
                        }
                    }
                }
            }
        }

        // Settings: theme, units, notifications. Editable only in edit mode.
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text("Theme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("dark" to "Dark", "system" to "System", "light" to "Light").forEach { (mode, label) ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { themeMode = mode },
                                enabled = isEditing,
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text("Currency", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("MAD" to "MAD (DH)", "EUR" to "EUR (€)", "USD" to "USD ($)").forEach { (curr, label) ->
                            FilterChip(
                                selected = currency == curr,
                                onClick = { currency = curr },
                                enabled = isEditing,
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text("Units", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("metric" to "Metric (g / kg)", "imperial" to "Imperial (oz / lb)").forEach { (unitMode, label) ->
                            FilterChip(
                                selected = units == unitMode,
                                onClick = { units = unitMode },
                                enabled = isEditing,
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("3.5-Hour Meal Spacing Alert", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Alerts when MMC waves have cleared the small intestine to avoid stacking",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { notificationsEnabled = it },
                            enabled = isEditing
                        )
                    }
                }
            }
        }

        // Data Portability (JSON & CSV Export / Import)
        item {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            var portabilityStatus by remember { mutableStateOf<String?>(null) }

            val exportJsonLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri != null) {
                    scope.launch {
                        val json = DataPortabilityManager.exportToJson(FodmapBulkApp.container.database)
                        context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                        portabilityStatus = "✓ Exported full JSON backup!"
                    }
                }
            }

            val exportCsvLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("text/csv")
            ) { uri ->
                if (uri != null) {
                    scope.launch {
                        val csv = DataPortabilityManager.exportToCsv(FodmapBulkApp.container.database)
                        context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
                        portabilityStatus = "✓ Exported CSV report!"
                    }
                }
            }

            val importJsonLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    scope.launch {
                        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        if (!text.isNullOrBlank()) {
                            val imported = DataPortabilityManager.importFromJson(FodmapBulkApp.container.database, text)
                            portabilityStatus = "✓ Imported $imported records from JSON!"
                        }
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Data Portability (JSON & CSV)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Export or restore all meal logs, custom Moroccan foods, biometrics/IBS logs, and GZCLP workout history.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { exportJsonLauncher.launch("fodmapbulk_backup.json") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Export JSON", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { exportCsvLauncher.launch("fodmapbulk_export.csv") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Export CSV", fontSize = 11.sp)
                        }
                    }
                    OutlinedButton(
                        onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Import JSON Backup", fontSize = 12.sp)
                    }
                    portabilityStatus?.let { st ->
                        Text(st, color = FodmapGreen, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
