package com.fodmapbulk.app.ui.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.data.local.DayPlanMealEntity
import com.fodmapbulk.app.data.local.FridgeItemEntity
import com.fodmapbulk.app.domain.model.FodmapRisk
import com.fodmapbulk.app.ui.theme.FodmapAmber
import com.fodmapbulk.app.ui.theme.FodmapGreen
import com.fodmapbulk.app.ui.theme.FodmapRed

@Composable
fun DayPlanScreen(
    viewModel: DayPlanViewModel = viewModel(
        factory = DayPlanViewModel.Factory(FodmapBulkApp.container.dayPlanDao)
    )
) {
    val state by viewModel.uiState.collectAsState()
    val fridgeItems by viewModel.fridgeItems.collectAsState()
    val meals by viewModel.meals.collectAsState()

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (state.selectedTab == 0) viewModel.openAddMealDialog() else viewModel.openAddFridgeDialog()
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = state.selectedTab) {
                Tab(
                    selected = state.selectedTab == 0,
                    onClick = { viewModel.selectTab(0) },
                    text = { Text("Daily Meal Plan") },
                    icon = { Icon(Icons.Default.Restaurant, contentDescription = null) }
                )
                Tab(
                    selected = state.selectedTab == 1,
                    onClick = { viewModel.selectTab(1) },
                    text = { Text("Fridge (${fridgeItems.size})") },
                    icon = { Icon(Icons.Default.Kitchen, contentDescription = null) }
                )
            }

            if (state.selectedTab == 0) {
                MealsTabContent(
                    state = state,
                    meals = meals,
                    onToggleHabit = viewModel::toggleHabit,
                    onDeleteMeal = viewModel::deleteMeal,
                    onAutoGenerate = viewModel::generatePlanFromFridge
                )
            } else {
                FridgeTabContent(
                    items = fridgeItems,
                    onDelete = viewModel::deleteFridgeItem,
                    onGeneratePlan = viewModel::generatePlanFromFridge
                )
            }
        }
    }

    if (state.showAddMealDialog) {
        AddMealDialog(
            onDismiss = viewModel::closeAddMealDialog,
            onAdd = viewModel::addMeal
        )
    }

    if (state.showAddFridgeDialog) {
        AddFridgeDialog(
            onDismiss = viewModel::closeAddFridgeDialog,
            onAdd = viewModel::addFridgeItem
        )
    }
}

@Composable
private fun MealsTabContent(
    state: DayPlanUiState,
    meals: List<DayPlanMealEntity>,
    onToggleHabit: (String) -> Unit,
    onDeleteMeal: (DayPlanMealEntity) -> Unit,
    onAutoGenerate: () -> Unit
) {
    val totalCalories = meals.sumOf { it.calories.toDouble() }.toFloat()
    val totalProtein = meals.sumOf { it.protein.toDouble() }.toFloat()
    val totalCarbs = meals.sumOf { it.carbs.toDouble() }.toFloat()
    val totalFat = meals.sumOf { it.fat.toDouble() }.toFloat()
    val maxStacking = meals.maxOfOrNull { it.stackingLoad } ?: 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Lean Bulk Progress",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = state.selectedDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MacroBadge("Calories", "${totalCalories.toInt()} / 2,900 kcal")
                        MacroBadge("Protein", "${totalProtein.toInt()}g")
                        MacroBadge("Carbs", "${totalCarbs.toInt()}g")
                        MacroBadge("Fat", "${totalFat.toInt()}g")
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    val stackColor = if (maxStacking < 1.0f) FodmapGreen else if (maxStacking < 1.5f) FodmapAmber else FodmapRed
                    Text(
                        text = "Peak FODMAP Stacking Load: ${"%.2f".format(maxStacking)} (${if (maxStacking < 1.0f) "Safe Green" else "Risk of Stacking"})",
                        color = stackColor,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Daily Bulking Habits",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    HabitCheckboxRow("💧 Drink 3L Water (spread through day)", state.habitWater) { onToggleHabit("water") }
                    HabitCheckboxRow("⏱️ Space meals by 3-4 hours (avoids stacking)", state.habitMealSpacing) { onToggleHabit("spacing") }
                    HabitCheckboxRow("⚡ 5g Creatine Monohydrate with warm water", state.habitCreatine) { onToggleHabit("creatine") }
                    HabitCheckboxRow("🌿 Digestive balance / Enzyme support", state.habitDigestion) { onToggleHabit("digestion") }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Planned Meals (${meals.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(onClick = onAutoGenerate) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.padding(2.dp))
                    Text("Auto Plan 2,900 kcal")
                }
            }
        }

        if (meals.isEmpty()) {
            item {
                Text(
                    text = "No meals planned for today. Tap 'Auto Plan 2,900 kcal' or use the + button to build your meals.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }

        items(meals, key = { it.id }) { meal ->
            val riskColor = when (meal.risk) {
                FodmapRisk.GREEN -> FodmapGreen
                FodmapRisk.AMBER -> FodmapAmber
                FodmapRisk.RED -> FodmapRed
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = meal.mealType,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "• ${meal.foodName}",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "${meal.grams}g | ${meal.calories.toInt()} kcal | P: ${meal.protein.toInt()}g • C: ${meal.carbs.toInt()}g • F: ${meal.fat.toInt()}g",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Stacking load: ${"%.2f".format(meal.stackingLoad)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = riskColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = { onDeleteMeal(meal) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
private fun FridgeTabContent(
    items: List<FridgeItemEntity>,
    onDelete: (FridgeItemEntity) -> Unit,
    onGeneratePlan: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Fridge & Pantry Inventory",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Keep track of low-FODMAP foods available at home. The planner can construct your daily 2,900 kcal meals based on what you have in stock.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = onGeneratePlan,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text("Build Day Plan from Fridge")
                    }
                }
            }
        }

        if (items.isEmpty()) {
            item {
                Text(
                    text = "Your fridge is currently empty. Tap the + button to add chicken, rice, eggs, oats, etc.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
        }

        items(items, key = { it.id }) { item ->
            val riskColor = when (item.risk) {
                FodmapRisk.GREEN -> FodmapGreen
                FodmapRisk.AMBER -> FodmapAmber
                FodmapRisk.RED -> FodmapRed
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = item.name, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${item.quantityGrams}g in stock • ${item.category}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        item.notes?.let {
                            Text(text = it, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Text(
                        text = item.risk.name,
                        color = riskColor,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    IconButton(onClick = { onDelete(item) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroBadge(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HabitCheckboxRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() })
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun AddMealDialog(
    onDismiss: () -> Unit,
    onAdd: (mealType: String, foodName: String, grams: Int, calories: Float, protein: Float, carbs: Float, fat: Float, stackingLoad: Float, risk: FodmapRisk) -> Unit
) {
    var mealType by remember { mutableStateOf("Breakfast") }
    var foodName by remember { mutableStateOf("") }
    var gramsText by remember { mutableStateOf("150") }
    var caloriesText by remember { mutableStateOf("350") }
    var proteinText by remember { mutableStateOf("25") }
    var carbsText by remember { mutableStateOf("45") }
    var fatText by remember { mutableStateOf("8") }

    val mealTypes = listOf("Breakfast", "Lunch", "Pre-workout", "Dinner", "Snack")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Planned Meal") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Text("Meal Type:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        mealTypes.take(3).forEach { t ->
                            OutlinedButton(
                                onClick = { mealType = t },
                                modifier = Modifier.weight(1f)
                            ) { Text(t, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
                        mealTypes.drop(3).forEach { t ->
                            OutlinedButton(
                                onClick = { mealType = t },
                                modifier = Modifier.weight(1f)
                            ) { Text(t, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = foodName,
                        onValueChange = { foodName = it },
                        label = { Text("Food name (e.g. Riz Jasmin + Poulet)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = gramsText,
                            onValueChange = { gramsText = it },
                            label = { Text("Grams") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = caloriesText,
                            onValueChange = { caloriesText = it },
                            label = { Text("Calories") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = proteinText,
                            onValueChange = { proteinText = it },
                            label = { Text("Protein (g)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = carbsText,
                            onValueChange = { carbsText = it },
                            label = { Text("Carbs (g)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = fatText,
                            onValueChange = { fatText = it },
                            label = { Text("Fat (g)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (foodName.isNotBlank()) {
                        onAdd(
                            mealType,
                            foodName,
                            gramsText.toIntOrNull() ?: 100,
                            caloriesText.toFloatOrNull() ?: 0f,
                            proteinText.toFloatOrNull() ?: 0f,
                            carbsText.toFloatOrNull() ?: 0f,
                            fatText.toFloatOrNull() ?: 0f,
                            0.4f,
                            FodmapRisk.GREEN
                        )
                    }
                },
                enabled = foodName.isNotBlank()
            ) { Text("Add Meal") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddFridgeDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, grams: Int, category: String, risk: FodmapRisk, notes: String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var gramsText by remember { mutableStateOf("500") }
    var category by remember { mutableStateOf("Protein") }
    var risk by remember { mutableStateOf(FodmapRisk.GREEN) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Item to Fridge / Pantry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name (e.g. Blanc de poulet)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gramsText,
                        onValueChange = { gramsText = it },
                        label = { Text("Quantity (grams)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category (e.g. Protein)") },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onAdd(name, gramsText.toIntOrNull() ?: 100, category, risk, notes.ifBlank { null })
                    }
                },
                enabled = name.isNotBlank()
            ) { Text("Save to Fridge") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
