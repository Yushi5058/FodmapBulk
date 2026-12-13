package com.fodmapbulk.app.ui.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import com.fodmapbulk.app.data.local.ChallengeStateEntity
import com.fodmapbulk.app.data.local.SavedMealEntity
import com.fodmapbulk.app.domain.engine.FodmapClassifier
import com.fodmapbulk.app.domain.engine.GuardrailSummary
import com.fodmapbulk.app.domain.model.FodmapStatusTag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.data.local.DayPlanMealEntity
import com.fodmapbulk.app.data.local.FridgeItemEntity
import com.fodmapbulk.app.data.local.LocalProductEntity
import com.fodmapbulk.app.domain.engine.DiarySlot
import com.fodmapbulk.app.domain.engine.NutritionMath
import com.fodmapbulk.app.domain.model.FodmapRisk
import com.fodmapbulk.app.ui.theme.FodmapAmber
import com.fodmapbulk.app.ui.theme.FodmapGreen
import com.fodmapbulk.app.ui.theme.FodmapRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayPlanScreen(
    viewModel: DayPlanViewModel = viewModel(
        factory = DayPlanViewModel.Factory(
            FodmapBulkApp.container.dayPlanDao,
            FodmapBulkApp.container.userSettingsDao
        )
    )
) {
    val state by viewModel.uiState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val fridgeItems by viewModel.fridgeItems.collectAsState()
    val meals by viewModel.meals.collectAsState()
    val savedMeals by viewModel.savedMeals.collectAsState()
    val challengeState by viewModel.challengeState.collectAsState()
    val guardrailSummary by viewModel.guardrailSummary.collectAsState()
    val favoriteProducts by viewModel.favoriteProducts.collectAsState()
    val recentProducts by viewModel.recentProducts.collectAsState()

    // Aggregate daily consumed macros
    val totalCalories = meals.sumOf { it.calories.toDouble() }.toFloat()
    val totalProtein = meals.sumOf { it.protein.toDouble() }.toFloat()
    val totalCarbs = meals.sumOf { it.carbs.toDouble() }.toFloat()
    val totalFat = meals.sumOf { it.fat.toDouble() }.toFloat()
    val totalStackingLoad = meals.sumOf { it.stackingLoad.toDouble() }.toFloat()

    val targetCalories = settings.getEffectiveTargetCalories()
    val targetProtein = settings.getEffectiveTargetProtein()
    val targetCarbs = settings.getEffectiveTargetCarbs()
    val targetFat = settings.getEffectiveTargetFat()
    val remainingCalories = targetCalories - totalCalories.toInt()

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Date Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.changeDate(-1) }) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Day")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clip(RoundedCornerShape(8.dp))
            ) {
                Icon(Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = state.selectedDate,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            IconButton(onClick = { viewModel.changeDate(1) }) {
                Icon(Icons.Default.ChevronRight, contentDescription = "Next Day")
            }
        }

        // Secondary Tab Row
        SecondaryTabRow(selectedTabIndex = state.selectedTab) {
            Tab(
                selected = state.selectedTab == 0,
                onClick = { viewModel.selectTab(0) },
                text = { Text("Diary", fontSize = 12.sp) }
            )
            Tab(
                selected = state.selectedTab == 1,
                onClick = { viewModel.selectTab(1) },
                text = { Text("Pantry (${fridgeItems.size})", fontSize = 12.sp) }
            )
        }

        when (state.selectedTab) {
            0 -> TrackerAndMealsContent(
                totalCalories = totalCalories,
                targetCalories = targetCalories,
                remainingCalories = remainingCalories,
                totalProtein = totalProtein,
                targetProtein = targetProtein,
                totalCarbs = totalCarbs,
                targetCarbs = targetCarbs,
                totalFat = totalFat,
                targetFat = targetFat,
                totalStackingLoad = totalStackingLoad,
                meals = meals,
                fridgeCount = fridgeItems.size,
                statusMessage = state.planGenerationMessage,
                isMealReminderActive = state.isMealReminderActive,
                activeCycleDay = state.activeCycleDay,
                onToggleMealReminder = viewModel::toggleMealReminder,
                onSelectCycleDay = viewModel::selectCycleDay,
                onGenerateFromFridge = viewModel::generatePlanFromFridge,
                onCopyPreviousDay = viewModel::copyPreviousDay,
                onAddMealClick = viewModel::openAddMealDialog,
                onEditMeal = viewModel::openEditMealDialog,
                onSaveMealAsReusable = viewModel::saveMealAsReusable,
                onDeleteMeal = viewModel::deleteMeal,
                onClearToday = viewModel::clearMealsToday,
                guardrailSummary = guardrailSummary,
                challengeState = challengeState,
                savedMeals = savedMeals,
                onToggleChallenge = viewModel::toggleLactoseChallenge,
                onLogChallengeDose = viewModel::logChallengeDose,
                onResetChallenge = viewModel::resetChallenge,
                onLogSavedMeal = { viewModel.logSavedMeal(it) },
                onDeleteSavedMeal = viewModel::deleteSavedMeal,
                favoriteProducts = favoriteProducts,
                recentProducts = recentProducts,
                onQuickLog = viewModel::openQuickLogDialog,
                onToggleFavorite = viewModel::toggleFavorite,
                onOpenCustomFood = { viewModel.openCustomFoodDialog() }
            )
            1 -> FridgeSetupContent(
                items = fridgeItems,
                onAddItemClick = viewModel::openAddFridgeDialog,
                onDeleteItem = viewModel::deleteFridgeItem
            )
        }

        state.editingMeal?.let { mealToEdit ->
            EditMealDialog(
                meal = mealToEdit,
                onDismiss = viewModel::closeEditMealDialog,
                onSave = { g, c, p, cb, f ->
                    viewModel.updateMeal(mealToEdit, g, c, p, cb, f)
                }
            )
        }
    }

    if (state.showAddMealDialog) {
        AddMealDialog(
            fridgeItems = fridgeItems,
            onDismiss = viewModel::closeAddMealDialog,
            onAdd = { type, name, grams, cals, prot, carbs, fat, risk ->
                viewModel.addMeal(type, name, grams, cals, prot, carbs, fat, risk = risk)
            }
        )
    }

    if (state.showAddFridgeDialog) {
        AddFridgeItemDialog(
            onDismiss = viewModel::closeAddFridgeDialog,
            onAdd = { name, grams, cat, risk, notes ->
                viewModel.addFridgeItem(name, grams, cat, risk, notes)
            }
        )
    }

    if (state.showCustomFoodDialog) {
        CustomFoodDialog(
            existing = state.editingCustomFood,
            onDismiss = viewModel::closeCustomFoodDialog,
            onSave = { name, brand, cals, prot, carbs, fat, servingGrams, servingLabel ->
                viewModel.saveCustomFood(
                    name = name,
                    brand = brand,
                    calories = cals,
                    protein = prot,
                    carbs = carbs,
                    fat = fat,
                    servingGrams = servingGrams,
                    servingLabel = servingLabel,
                    editing = state.editingCustomFood
                )
            }
        )
    }

    state.quickLogProduct?.let { product ->
        QuickLogProductDialog(
            product = product,
            onDismiss = viewModel::closeQuickLogDialog,
            onLog = { grams, slot -> viewModel.logProduct(product, grams, slot) }
        )
    }
}

@Composable
private fun TrackerAndMealsContent(
    totalCalories: Float,
    targetCalories: Int,
    remainingCalories: Int,
    totalProtein: Float,
    targetProtein: Int,
    totalCarbs: Float,
    targetCarbs: Int,
    totalFat: Float,
    targetFat: Int,
    totalStackingLoad: Float,
    meals: List<DayPlanMealEntity>,
    fridgeCount: Int,
    statusMessage: String?,
    isMealReminderActive: Boolean,
    activeCycleDay: Int,
    onToggleMealReminder: () -> Unit,
    onSelectCycleDay: (Int) -> Unit,
    onGenerateFromFridge: () -> Unit,
    onCopyPreviousDay: () -> Unit,
    onAddMealClick: () -> Unit,
    onEditMeal: (DayPlanMealEntity) -> Unit,
    onSaveMealAsReusable: (DayPlanMealEntity) -> Unit,
    onDeleteMeal: (DayPlanMealEntity) -> Unit,
    onClearToday: () -> Unit,
    guardrailSummary: GuardrailSummary,
    challengeState: ChallengeStateEntity,
    savedMeals: List<SavedMealEntity>,
    onToggleChallenge: (Boolean) -> Unit,
    onLogChallengeDose: (Int, Int) -> Unit,
    onResetChallenge: () -> Unit,
    onLogSavedMeal: (SavedMealEntity) -> Unit,
    onDeleteSavedMeal: (SavedMealEntity) -> Unit,
    favoriteProducts: List<LocalProductEntity>,
    recentProducts: List<LocalProductEntity>,
    onQuickLog: (LocalProductEntity) -> Unit,
    onToggleFavorite: (LocalProductEntity) -> Unit,
    onOpenCustomFood: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 3-Day Cycle Selector Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("3-Day Plan:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                listOf(1 to "Day 1", 2 to "Day 2", 3 to "Day 3").forEach { (day, label) ->
                    FilterChip(
                        selected = activeCycleDay == day,
                        onClick = { onSelectCycleDay(day) },
                        label = { Text(label, fontSize = 11.sp, fontWeight = if (activeCycleDay == day) FontWeight.Bold else FontWeight.Normal) }
                    )
                }
            }
        }

        // 4-Hour Reminder Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            if (isMealReminderActive) Icons.Default.NotificationsActive else Icons.Default.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "4-Hour Meal Reminders",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Alerts every 4 hrs (08:00, 12:00, 16:00, 20:00) for 3-day plan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = isMealReminderActive,
                        onCheckedChange = { onToggleMealReminder() }
                    )
                }
            }
        }
        // Macro & Calorie Summary Card (MacroFactor / Cronometer Inspired)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Calories Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Calories Intake",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${totalCalories.toInt()} / $targetCalories kcal",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Surface(
                            color = if (remainingCalories >= 0) FodmapGreen.copy(alpha = 0.15f) else FodmapAmber.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (remainingCalories >= 0) "$remainingCalories kcal left" else "${-remainingCalories} kcal surplus",
                                color = if (remainingCalories >= 0) FodmapGreen else FodmapAmber,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Main Calorie Progress Bar
                    LinearProgressIndicator(
                        progress = { (totalCalories / targetCalories).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Macro Breakdown Bars (Protein, Carbs, Fat)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MacroProgressBar(
                            label = if (totalProtein >= targetProtein) "Protein ✓" else "Protein",
                            current = totalProtein,
                            target = targetProtein,
                            unit = "g",
                            color = if (totalProtein >= targetProtein) FodmapGreen else Color(0xFF2196F3),
                            modifier = Modifier.weight(1f)
                        )
                        MacroProgressBar(
                            label = "Carbs",
                            current = totalCarbs,
                            target = targetCarbs,
                            unit = "g",
                            color = Color(0xFFFF9800),
                            modifier = Modifier.weight(1f)
                        )
                        MacroProgressBar(
                            label = "Fat",
                            current = totalFat,
                            target = targetFat,
                            unit = "g",
                            color = Color(0xFF4CAF50),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Stacking Load Risk Indicator
                    val stackingColor = when {
                        totalStackingLoad <= 2.0f -> FodmapGreen
                        totalStackingLoad <= 3.5f -> FodmapAmber
                        else -> FodmapRed
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Stacking Load: ${"%.2f".format(totalStackingLoad)}x",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (totalStackingLoad <= 2.0f) "Safe gut zone" else "Caution: space meals 3-4h",
                            color = stackingColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Action Buttons: Generate from Pantry, Copy Previous Day & Log Food
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onGenerateFromFridge,
                        modifier = Modifier.weight(1.3f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Build Plan from Pantry", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = onAddMealClick,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Log Food", fontSize = 12.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onCopyPreviousDay,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Previous Day", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onOpenCustomFood,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Custom Food", fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            QuickAddFoodCard(
                favorites = favoriteProducts,
                recents = recentProducts,
                onQuickLog = onQuickLog,
                onToggleFavorite = onToggleFavorite
            )
        }

        // Monash Phase 1 Daily FODMAP Cap Guardrails Card
        item {
            FodmapGuardrailsCard(guardrailSummary = guardrailSummary)
        }

        // Perly Lactose Reintroduction Challenge Mode
        item {
            LactoseChallengeCard(
                challengeState = challengeState,
                onToggleChallenge = onToggleChallenge,
                onLogDose = onLogChallengeDose,
                onReset = onResetChallenge
            )
        }

        // Reusable Saved Meals Quick-Log
        if (savedMeals.isNotEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Reusable Saved Meals (Tap to Log)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        savedMeals.take(5).forEach { saved ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { onLogSavedMeal(saved) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "+ ${saved.title} (${saved.calories.toInt()} kcal, ${saved.protein.toInt()}g P)",
                                        fontSize = 12.sp
                                    )
                                }
                                IconButton(onClick = { onDeleteSavedMeal(saved) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Saved", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        statusMessage?.let { msg ->
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Logged Meals Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Meals Today (${meals.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (meals.isNotEmpty()) {
                    TextButton(onClick = onClearToday) {
                        Text("Clear All", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        if (meals.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Restaurant,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No meals logged for this day yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (fridgeCount > 0) "Tap 'Build Plan from Pantry' to auto-generate a $targetCalories kcal lean bulk plan!" else "Add ingredients to your Pantry first.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            // Canonical diary slots. Legacy meal names are folded into these four groups.
            DiarySlot.ORDERED.forEach { slot ->
                val slotMeals = meals.filter { DiarySlot.fromLegacy(it.mealType) == slot }
                item {
                    val subCals = slotMeals.sumOf { it.calories.toDouble() }.toInt()
                    val subProt = slotMeals.sumOf { it.protein.toDouble() }.toInt()
                    val subCarbs = slotMeals.sumOf { it.carbs.toDouble() }.toInt()
                    val subFat = slotMeals.sumOf { it.fat.toDouble() }.toInt()

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = slot.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (slotMeals.isEmpty()) "No entries"
                                    else "$subCals kcal | P: ${subProt}g | C: ${subCarbs}g | F: ${subFat}g",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            slotMeals.forEach { meal ->
                                MealRowItem(
                                    meal = meal,
                                    onEdit = { onEditMeal(meal) },
                                    onSaveReusable = { onSaveMealAsReusable(meal) },
                                    onDelete = { onDeleteMeal(meal) }
                                )
                            }

                            TextButton(onClick = onAddMealClick) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add to ${slot.label}", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun QuickAddFoodCard(
    favorites: List<LocalProductEntity>,
    recents: List<LocalProductEntity>,
    onQuickLog: (LocalProductEntity) -> Unit,
    onToggleFavorite: (LocalProductEntity) -> Unit
) {
    if (favorites.isEmpty() && recents.isEmpty()) return
    val recentOnly = recents.filter { recent -> favorites.none { it.barcode == recent.barcode } }.take(5)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Quick Add",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (favorites.isNotEmpty()) {
                Text(
                    text = "Favorites",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                favorites.take(5).forEach { product ->
                    ProductQuickRow(product, onQuickLog, onToggleFavorite, isFavorite = true)
                }
            }
            if (recentOnly.isNotEmpty()) {
                Text(
                    text = "Recent",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                recentOnly.forEach { product ->
                    ProductQuickRow(product, onQuickLog, onToggleFavorite, isFavorite = false)
                }
            }
        }
    }
}

@Composable
private fun ProductQuickRow(
    product: LocalProductEntity,
    onQuickLog: (LocalProductEntity) -> Unit,
    onToggleFavorite: (LocalProductEntity) -> Unit,
    isFavorite: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(
            onClick = { onQuickLog(product) },
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "${product.productName} • ${product.caloriesPer100g?.toInt() ?: 0} kcal/100g",
                fontSize = 12.sp
            )
        }
        TextButton(onClick = { onToggleFavorite(product) }) {
            Text(
                text = if (isFavorite) "★" else "☆",
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun CustomFoodDialog(
    existing: LocalProductEntity?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        brand: String?,
        calories: Float,
        protein: Float,
        carbs: Float,
        fat: Float,
        servingGrams: Float?,
        servingLabel: String?
    ) -> Unit
) {
    var name by remember { mutableStateOf(existing?.productName.orEmpty()) }
    var brand by remember { mutableStateOf(existing?.brand.orEmpty()) }
    var servingGramsText by remember { mutableStateOf(existing?.servingGrams?.toInt()?.toString().orEmpty()) }
    var servingLabel by remember { mutableStateOf(existing?.servingLabel.orEmpty()) }
    var perServing by remember { mutableStateOf(false) }
    var caloriesText by remember { mutableStateOf(existing?.caloriesPer100g?.toInt()?.toString().orEmpty()) }
    var proteinText by remember { mutableStateOf(existing?.proteinPer100g?.toInt()?.toString().orEmpty()) }
    var carbsText by remember { mutableStateOf(existing?.carbsPer100g?.toInt()?.toString().orEmpty()) }
    var fatText by remember { mutableStateOf(existing?.fatPer100g?.toInt()?.toString().orEmpty()) }

    val servingGrams = servingGramsText.toFloatOrNull()
    val calories = caloriesText.toFloatOrNull() ?: 0f
    val protein = proteinText.toFloatOrNull() ?: 0f
    val carbs = carbsText.toFloatOrNull() ?: 0f
    val fat = fatText.toFloatOrNull() ?: 0f

    val valid = name.isNotBlank() && calories >= 0f && protein >= 0f && carbs >= 0f && fat >= 0f &&
        (!perServing || (servingGrams != null && servingGrams > 0f))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Custom Food" else "Edit Custom Food") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Food name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Brand (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !perServing,
                        onClick = { perServing = false },
                        label = { Text("Per 100 g") }
                    )
                    FilterChip(
                        selected = perServing,
                        onClick = { perServing = true },
                        label = { Text("Per serving") }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = servingGramsText,
                        onValueChange = { servingGramsText = it },
                        label = { Text("Serving size (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = servingLabel,
                        onValueChange = { servingLabel = it },
                        label = { Text("Serving name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = if (perServing) "Enter macros for one serving; they are converted to per 100 g."
                    else "Enter macros per 100 g.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = caloriesText,
                        onValueChange = { caloriesText = it },
                        label = { Text("kcal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = proteinText,
                        onValueChange = { proteinText = it },
                        label = { Text("Protein g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = carbsText,
                        onValueChange = { carbsText = it },
                        label = { Text("Carbs g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fatText,
                        onValueChange = { fatText = it },
                        label = { Text("Fat g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = valid,
                onClick = {
                    val grams = servingGrams?.takeIf { it > 0f }
                    fun normalize(value: Float): Float =
                        if (perServing && grams != null) NutritionMath.perServingToPer100g(value, grams) ?: 0f
                        else value
                    onSave(
                        name.trim(),
                        brand.trim().ifBlank { null },
                        normalize(calories),
                        normalize(protein),
                        normalize(carbs),
                        normalize(fat),
                        grams,
                        servingLabel.trim().ifBlank { null }
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun QuickLogProductDialog(
    product: LocalProductEntity,
    onDismiss: () -> Unit,
    onLog: (grams: Float, slot: DiarySlot) -> Unit
) {
    var gramsText by remember { mutableStateOf((product.servingGrams ?: 100f).toInt().toString()) }
    var slot by remember { mutableStateOf(DiarySlot.SNACKS) }
    val grams = gramsText.toFloatOrNull() ?: 0f
    val portion = NutritionMath.portion(
        caloriesPer100g = product.caloriesPer100g ?: 0f,
        proteinPer100g = product.proteinPer100g ?: 0f,
        carbsPer100g = product.carbsPer100g ?: 0f,
        fatPer100g = product.fatPer100g ?: 0f,
        grams = grams
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(product.productName) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it },
                    label = { Text("Grams") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "%.0f kcal • P %.1f g • C %.1f g • F %.1f g".format(
                        portion.calories, portion.protein, portion.carbs, portion.fat
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DiarySlot.ORDERED.forEach { option ->
                        FilterChip(
                            selected = slot == option,
                            onClick = { slot = option },
                            label = { Text(option.label, fontSize = 11.sp) }
                        )
                    }
                }
                if (product.isEstimated) {
                    Text(
                        text = "AI-estimated nutrition. Review before relying on it.",
                        style = MaterialTheme.typography.labelSmall,
                        color = FodmapAmber
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = grams > 0f,
                onClick = { onLog(grams, slot) }
            ) { Text("Log") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun MacroProgressBar(
    label: String,
    current: Float,
    target: Int,
    unit: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Text(
                text = "${current.toInt()}/$target$unit",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { if (target > 0) (current / target).coerceIn(0f, 1f) else 0f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color
        )
    }
}

@Composable
private fun FodmapGuardrailsCard(guardrailSummary: GuardrailSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (guardrailSummary.hasWarnings) FodmapAmber.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Monash Phase 1 Daily Cap Guardrails",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (guardrailSummary.hasWarnings) {
                    Surface(
                        color = FodmapAmber.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Cap Warning",
                            color = FodmapAmber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            guardrailSummary.caps.forEach { cap ->
                val color = when (cap.status) {
                    FodmapRisk.GREEN -> FodmapGreen
                    FodmapRisk.AMBER -> FodmapAmber
                    FodmapRisk.RED -> FodmapRed
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = cap.label,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = cap.hint,
                        style = MaterialTheme.typography.labelSmall,
                        color = color,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (guardrailSummary.avoidItemsLogged.isNotEmpty()) {
                Surface(
                    color = FodmapRed.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = FodmapRed, modifier = Modifier.size(16.dp))
                        Text(
                            text = "High-FODMAP / Avoid logged: ${guardrailSummary.avoidItemsLogged.joinToString()}",
                            color = FodmapRed,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LactoseChallengeCard(
    challengeState: ChallengeStateEntity,
    onToggleChallenge: (Boolean) -> Unit,
    onLogDose: (Int, Int) -> Unit,
    onReset: () -> Unit
) {
    val now = System.currentTimeMillis()
    val elapsedMs = if (challengeState.lastDoseAtMillis > 0L) (now - challengeState.lastDoseAtMillis).coerceAtLeast(0L) else 0L
    val twentyFourHoursMs = 24L * 60L * 60L * 1000L
    val remainingMs = (twentyFourHoursMs - elapsedMs).coerceAtLeast(0L)
    val remainingHours = (remainingMs / (60L * 60L * 1000L)).toInt()
    val remainingMins = ((remainingMs % (60L * 60L * 1000L)) / (60L * 1000L)).toInt()

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = challengeState.challengeName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Day 1: 80g • Day 2: 160g • Day 3: 240–250g",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = challengeState.isActive,
                    onCheckedChange = onToggleChallenge
                )
            }

            if (challengeState.isActive) {
                challengeState.resetWarningMessage?.let { warn ->
                    Surface(
                        color = FodmapRed.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = warn,
                                color = FodmapRed,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = onReset) {
                                Text("Reset / Postpone Test", color = FodmapRed, fontSize = 11.sp)
                            }
                        }
                    }
                }

                if (challengeState.lastDoseAtMillis > 0L) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (remainingMs > 0L) {
                                "24h Symptom Readout Timer: ${remainingHours}h ${remainingMins}m left (Day ${challengeState.currentDay}, ${challengeState.lastDoseGrams}g)"
                            } else {
                                "24h window complete! Safe to advance or log symptom outcome."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(onClick = { onLogDose(1, 80) }, modifier = Modifier.weight(1f)) {
                        Text("D1 80g", fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = { onLogDose(2, 160) }, modifier = Modifier.weight(1f)) {
                        Text("D2 160g", fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = { onLogDose(3, 245) }, modifier = Modifier.weight(1f)) {
                        Text("D3 245g", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun MealRowItem(
    meal: DayPlanMealEntity,
    onEdit: () -> Unit,
    onSaveReusable: () -> Unit,
    onDelete: () -> Unit
) {
    val riskColor = when (meal.risk) {
        FodmapRisk.GREEN -> FodmapGreen
        FodmapRisk.AMBER -> FodmapAmber
        FodmapRisk.RED -> FodmapRed
    }
    val statusTag = FodmapStatusTag.fromString(meal.fodmapStatusTag)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(riskColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = meal.foodName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${meal.grams}g | ${meal.calories.toInt()} kcal | P: ${meal.protein.toInt()}g C: ${meal.carbs.toInt()}g F: ${meal.fat.toInt()}g",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = statusTag.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = riskColor,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Row {
            IconButton(onClick = onSaveReusable) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = "Save as Reusable Meal", tint = MaterialTheme.colorScheme.secondary)
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun EditMealDialog(
    meal: DayPlanMealEntity,
    onDismiss: () -> Unit,
    onSave: (grams: Int, calories: Float, protein: Float, carbs: Float, fat: Float) -> Unit
) {
    var gramsText by remember { mutableStateOf(meal.grams.toString()) }
    var caloriesText by remember { mutableStateOf(meal.calories.toInt().toString()) }
    var proteinText by remember { mutableStateOf(meal.protein.toInt().toString()) }
    var carbsText by remember { mutableStateOf(meal.carbs.toInt().toString()) }
    var fatText by remember { mutableStateOf(meal.fat.toInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit ${meal.foodName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Meal: ${meal.mealType}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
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
                        label = { Text("Kcal") },
                        modifier = Modifier.weight(1f)
                    )
                }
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
        },
        confirmButton = {
            Button(
                onClick = {
                    val g = gramsText.toIntOrNull() ?: meal.grams
                    val c = caloriesText.toFloatOrNull() ?: meal.calories
                    val p = proteinText.toFloatOrNull() ?: meal.protein
                    val cb = carbsText.toFloatOrNull() ?: meal.carbs
                    val f = fatText.toFloatOrNull() ?: meal.fat
                    onSave(g, c, p, cb, f)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun FridgeSetupContent(
    items: List<FridgeItemEntity>,
    onAddItemClick: () -> Unit,
    onDeleteItem: (FridgeItemEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Pantry",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "The planner builds meals exclusively using items listed here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(onClick = onAddItemClick) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Item")
                }
            }
        }

        if (items.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Kitchen, contentDescription = null, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Your pantry is empty!", fontWeight = FontWeight.Bold)
                        Text(
                            text = "Add staples like Jasmine Rice, Chicken Breast, Eggs, Olive Oil, or Oats so the AI and planner can build your meals.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(items, key = { it.id }) { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = item.name, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${item.quantityGrams}g in stock | ${item.category}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteItem(item) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitsContent(
    state: DayPlanUiState,
    onToggleHabit: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Gut & Bulking Daily Habits",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Key scientific IBS habits to maximize mass without bloating or motility disturbances.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            HabitCheckItem(
                title = "3 to 4-Hour Meal Spacing",
                subtitle = "Allows Migrating Motor Complex (MMC) waves to clear small intestine",
                checked = state.habitMealSpacing,
                onToggle = { onToggleHabit("spacing") }
            )
        }

        item {
            HabitCheckItem(
                title = "Hydration: 3.5+ Liters of Water",
                subtitle = "Drink between meals, not in large volumes during meals",
                checked = state.habitWater,
                onToggle = { onToggleHabit("water") }
            )
        }

        item {
            HabitCheckItem(
                title = "15-Min Post-Meal Digestion Walk",
                subtitle = "Speeds gastric transit and dampens post-prandial blood sugar spikes",
                checked = state.habitDigestionWalk,
                onToggle = { onToggleHabit("walk") }
            )
        }

        item {
            HabitCheckItem(
                title = "Ginger Tea (Sknjbir)",
                subtitle = "Natural prokinetic that stimulates stomach emptying",
                checked = state.habitGingerTea,
                onToggle = { onToggleHabit("ginger") }
            )
        }

        item {
            HabitCheckItem(
                title = "Digestive Enzymes / Lactase (if needed)",
                subtitle = "Take with first bite of any amber or mixed food",
                checked = state.habitEnzymes,
                onToggle = { onToggleHabit("enzymes") }
            )
        }
    }
}

@Composable
private fun HabitCheckItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp)),
        colors = CardDefaults.cardColors(
            containerColor = if (checked) FodmapGreen.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (checked) FodmapGreen else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(text = title, fontWeight = FontWeight.Bold)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddMealDialog(
    fridgeItems: List<FridgeItemEntity>,
    onDismiss: () -> Unit,
    onAdd: (
        type: String,
        name: String,
        grams: Int,
        calories: Float,
        protein: Float,
        carbs: Float,
        fat: Float,
        risk: FodmapRisk
    ) -> Unit
) {
    var mealType by remember { mutableStateOf("Breakfast") }
    var foodName by remember { mutableStateOf("") }
    var gramsText by remember { mutableStateOf("150") }
    var caloriesText by remember { mutableStateOf("450") }
    var proteinText by remember { mutableStateOf("30") }
    var carbsText by remember { mutableStateOf("50") }
    var fatText by remember { mutableStateOf("10") }
    var mealTypeExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Food to Meal Plan", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(
                    expanded = mealTypeExpanded,
                    onExpandedChange = { mealTypeExpanded = !mealTypeExpanded }
                ) {
                    OutlinedTextField(
                        value = mealType,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Meal Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = mealTypeExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = mealTypeExpanded,
                        onDismissRequest = { mealTypeExpanded = false }
                    ) {
                        listOf("Breakfast", "Mid-Day", "Lunch", "Pre-Gym", "Dinner", "Snacks").forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t) },
                                onClick = {
                                    mealType = t
                                    mealTypeExpanded = false
                                }
                            )
                        }
                    }
                }

                if (fridgeItems.isNotEmpty()) {
                    Text(
                        text = "Quick pick from Pantry:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        fridgeItems.take(3).forEach { f ->
                            OutlinedButton(
                                onClick = {
                                    foodName = f.name
                                    gramsText = f.quantityGrams.toString()
                                },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)
                            ) {
                                Text(f.name.take(15), fontSize = 10.sp)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = foodName,
                    onValueChange = { foodName = it },
                    label = { Text("Food Name") },
                    modifier = Modifier.fillMaxWidth()
                )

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
                        label = { Text("Kcal") },
                        modifier = Modifier.weight(1f)
                    )
                }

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
        },
        confirmButton = {
            Button(
                onClick = {
                    if (foodName.isNotBlank()) {
                        val g = gramsText.toIntOrNull() ?: 100
                        val c = caloriesText.toFloatOrNull() ?: 0f
                        val p = proteinText.toFloatOrNull() ?: 0f
                        val cb = carbsText.toFloatOrNull() ?: 0f
                        val f = fatText.toFloatOrNull() ?: 0f
                        val autoRisk = FodmapClassifier.classify(foodName.trim()).risk
                        onAdd(mealType, foodName.trim(), g, c, p, cb, f, autoRisk)
                    }
                },
                enabled = foodName.isNotBlank()
            ) {
                Text("Log Food")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddFridgeItemDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, grams: Int, cat: String, risk: FodmapRisk, notes: String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var gramsText by remember { mutableStateOf("500") }
    var category by remember { mutableStateOf("Protein") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Item to Pantry", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name (e.g. Chicken Breast, Jasmine Rice)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it },
                    label = { Text("Available Quantity (grams)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (Protein, Grain, Vegetable, Fat, Dairy)") },
                    modifier = Modifier.fillMaxWidth()
                )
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
                        val g = gramsText.toIntOrNull() ?: 100
                        val autoRisk = FodmapClassifier.classify(name.trim()).risk
                        onAdd(name.trim(), g, category.trim(), autoRisk, notes.trim().ifBlank { null })
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Add to Pantry")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
