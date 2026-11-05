package com.fodmapbulk.app.ui.settings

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.ui.theme.FodmapGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(FodmapBulkApp.container.userSettingsDao)
    )
) {
    val settings by viewModel.settings.collectAsState()
    val saveMessage by viewModel.saveMessage.collectAsState()

    var ageText by remember(settings.age) { mutableStateOf(settings.age.toString()) }
    var gender by remember(settings.gender) { mutableStateOf(settings.gender) }
    var heightText by remember(settings.heightCm) { mutableStateOf(settings.heightCm.toInt().toString()) }
    var weightText by remember(settings.weightKg) { mutableStateOf(settings.weightKg.toInt().toString()) }
    var activityLevel by remember(settings.activityLevel) { mutableStateOf(settings.activityLevel) }
    var goal by remember(settings.goal) { mutableStateOf(settings.goal) }
    var surplusText by remember(settings.surplusCalories) { mutableStateOf(settings.surplusCalories.toString()) }
    var numberOfMeals by remember(settings.numberOfMeals) { mutableIntStateOf(settings.numberOfMeals) }

    var activityExpanded by remember { mutableStateOf(false) }
    var goalExpanded by remember { mutableStateOf(false) }

    // Live calculations
    val age = ageText.toIntOrNull() ?: 25
    val height = heightText.toFloatOrNull() ?: 178f
    val weight = weightText.toFloatOrNull() ?: 72f
    val surplus = surplusText.toIntOrNull() ?: 300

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
    val targetCalories = when (goal.lowercase()) {
        "maintenance" -> tdee
        "lean_bulk" -> tdee + surplus
        "aggressive_bulk" -> tdee + 500
        "cut" -> (tdee - 400).coerceAtLeast(1400)
        else -> tdee + surplus
    }
    val targetProtein = (weight * 2.0f).toInt()
    val targetFat = (weight * 0.95f).toInt()
    val targetCarbs = ((targetCalories - (targetProtein * 4) - (targetFat * 9)).coerceAtLeast(400) / 4f).toInt()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "TDEE Calculator & App Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Configure your metabolic targets (TDEE Calculator), number of meals, theme, and units.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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

        // TDEE & Bodybuilding Profile Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "1. TDEE & Calorie Calculator",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    // Gender Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = gender.equals("male", ignoreCase = true),
                            onClick = { gender = "male" },
                            label = { Text("Male") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = gender.equals("female", ignoreCase = true),
                            onClick = { gender = "female" },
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
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { heightText = it },
                            label = { Text("Height (cm)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { weightText = it },
                            label = { Text("Weight (kg)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    // Activity Level Dropdown
                    ExposedDropdownMenuBox(
                        expanded = activityExpanded,
                        onExpandedChange = { activityExpanded = !activityExpanded }
                    ) {
                        OutlinedTextField(
                            value = activityLevel.replaceFirstChar { it.uppercase() },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Activity Level") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = activityExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = activityExpanded,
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
                                    onClick = {
                                        activityLevel = key
                                        activityExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Goal Dropdown
                    ExposedDropdownMenuBox(
                        expanded = goalExpanded,
                        onExpandedChange = { goalExpanded = !goalExpanded }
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
                            label = { Text("Fitness Goal") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = goalExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = goalExpanded,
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
                                    onClick = {
                                        goal = key
                                        goalExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Number of Meals selector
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
                                label = { Text("$num Meals") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Calculated Results Preview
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
                                Text("Target Bulking Calories:", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                Text("$targetCalories kcal", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Macro Split: ${targetProtein}g Protein (2g/kg) • ${targetCarbs}g Carbs • ${targetFat}g Fat",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Button(
                        onClick = {
                            viewModel.updateProfileAndTdee(
                                age = age,
                                gender = gender,
                                heightCm = height,
                                weightKg = weight,
                                activityLevel = activityLevel,
                                goal = goal,
                                surplusCalories = surplus,
                                numberOfMeals = numberOfMeals
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Targets & Update Day Planner")
                    }
                }
            }
        }

        // Appearance & Theme Card
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "2. Appearance",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("system" to "System", "dark" to "Dark", "light" to "Light").forEach { (mode, label) ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.updateAppearance(mode) },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // General Preferences Card (Currency & Units)
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "3. General & Units",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(text = "Currency for Grocery & Budget:", style = MaterialTheme.typography.bodySmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("MAD" to "MAD (DH)", "EUR" to "EUR (€)", "USD" to "USD ($)").forEach { (curr, label) ->
                            FilterChip(
                                selected = settings.currency == curr,
                                onClick = { viewModel.updateGeneral(curr, settings.units) },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Notifications & Alerts Card
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "4. Digestion & Notifications",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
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
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { viewModel.updateNotifications(it, settings.mealSpacingAlertHours) }
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

