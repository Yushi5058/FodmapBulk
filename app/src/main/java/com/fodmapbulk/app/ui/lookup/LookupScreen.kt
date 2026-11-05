package com.fodmapbulk.app.ui.lookup

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.data.local.DayPlanMealEntity
import com.fodmapbulk.app.data.local.FoodEntity
import com.fodmapbulk.app.data.local.FridgeItemEntity
import com.fodmapbulk.app.data.local.GroceryItemEntity
import com.fodmapbulk.app.domain.model.FodmapRisk
import com.fodmapbulk.app.ui.theme.FodmapAmber
import com.fodmapbulk.app.ui.theme.FodmapGreen
import com.fodmapbulk.app.ui.theme.FodmapRed
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LookupScreen(
    viewModel: LookupViewModel = viewModel(
        factory = LookupViewModel.Factory(FodmapBulkApp.container.foodRepository)
    )
) {
    val query by viewModel.query.collectAsState()
    val foods by viewModel.foods.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val selectedRisk by viewModel.selectedRisk.collectAsState()
    val selected by viewModel.selectedFood.collectAsState()
    val grams by viewModel.grams.collectAsState()
    val analysis by viewModel.analysis.collectAsState()
    val scope = rememberCoroutineScope()
    var actionMessage by remember { mutableStateOf("") }
    var selectedMealType by remember { mutableStateOf("Breakfast") }
    var mealTypeExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val currentFood = selected
        if (currentFood == null) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "FODMAP Food Directory",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${foods.size} verified items with Monash traffic light portions",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Search Bar
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::setQuery,
                label = { Text("Search foods (e.g. Rice, Banana, Ebly, Chicken)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Category Chips Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val allCats = listOf("All") + categories
                allCats.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { viewModel.selectCategory(cat) },
                        label = { Text(cat) }
                    )
                }
            }

            // Risk Filter Chips Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedRisk == null,
                    onClick = { viewModel.selectRisk(null) },
                    label = { Text("All Risks") }
                )
                FilterChip(
                    selected = selectedRisk == FodmapRisk.GREEN,
                    onClick = { viewModel.selectRisk(if (selectedRisk == FodmapRisk.GREEN) null else FodmapRisk.GREEN) },
                    label = { Text("Green (Safe)") }
                )
                FilterChip(
                    selected = selectedRisk == FodmapRisk.AMBER,
                    onClick = { viewModel.selectRisk(if (selectedRisk == FodmapRisk.AMBER) null else FodmapRisk.AMBER) },
                    label = { Text("Amber (Moderate)") }
                )
                FilterChip(
                    selected = selectedRisk == FodmapRisk.RED,
                    onClick = { viewModel.selectRisk(if (selectedRisk == FodmapRisk.RED) null else FodmapRisk.RED) },
                    label = { Text("Red (High Trigger)") }
                )
            }

            // Food Cards List
            if (foods.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No foods found matching \"$query\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(foods, key = { it.id }) { food ->
                        FoodListItemCard(
                            food = food,
                            onClick = { viewModel.selectFood(food) }
                        )
                    }
                }
            }
        } else {
            // Detailed Food Scale & Stacking View
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    actionMessage = ""
                    viewModel.clearSelection()
                }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = currentFood.nameEn,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            currentFood.nameFr?.let {
                                Text(text = it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = "Category: ${currentFood.category} | FODMAP: ${currentFood.primaryFodmapSubgroup}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            currentFood.notes?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Portion Scale: $grams g",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedTextField(
                                    value = grams.toString(),
                                    onValueChange = { value ->
                                        value.toIntOrNull()?.let { viewModel.setGrams(it) }
                                    },
                                    label = { Text("Grams") },
                                    modifier = Modifier.width(100.dp),
                                    singleLine = true
                                )
                            }

                            Slider(
                                value = grams.toFloat(),
                                onValueChange = { viewModel.setGrams(it.toInt()) },
                                valueRange = 0f..1000f,
                                steps = 99
                            )

                            // Quick Gram Increments
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(30, 50, 75, 100, 150, 200, 300).forEach { preset ->
                                    OutlinedButton(
                                        onClick = { viewModel.setGrams(preset) },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)
                                    ) {
                                        Text("${preset}g", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Macro & Risk Analysis
                analysis?.let { result ->
                    item {
                        val riskColor = when (result.risk) {
                            FodmapRisk.GREEN -> FodmapGreen
                            FodmapRisk.AMBER -> FodmapAmber
                            FodmapRisk.RED -> FodmapRed
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = riskColor.copy(alpha = 0.1f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Traffic Light: ${result.risk.name}",
                                        color = riskColor,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Safe Green: ≤ ${currentFood.greenMaxGrams}g",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                LinearProgressIndicator(
                                    progress = { (result.stackingLoad / 2f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = riskColor
                                )

                                Text(
                                    text = "Stacking Load: ${"%.2f".format(result.stackingLoad)}x of single-meal limit",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    MacroStatItem(label = "Calories", value = "${result.calories.toInt()} kcal")
                                    MacroStatItem(label = "Protein", value = "${"%.1f".format(result.protein)}g")
                                    MacroStatItem(label = "Carbs", value = "${"%.1f".format(result.carbs)}g")
                                    MacroStatItem(label = "Fat", value = "${"%.1f".format(result.fat)}g")
                                }
                            }
                        }
                    }
                }

                if (actionMessage.isNotBlank()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = FodmapGreen.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = actionMessage,
                                color = FodmapGreen,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // Quick Destination Actions
                item {
                    Text(
                        text = "Add to Plan or List:",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                analysis?.let { res ->
                                    scope.launch {
                                        FodmapBulkApp.container.groceryDao.insertItem(
                                            GroceryItemEntity(
                                                name = "${currentFood.nameEn} (${grams}g)",
                                                quantity = "${grams}g",
                                                category = currentFood.category,
                                                risk = res.risk
                                            )
                                        )
                                        actionMessage = "✓ Added ${grams}g ${currentFood.nameEn} to Grocery List!"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("To Grocery")
                        }

                        OutlinedButton(
                            onClick = {
                                analysis?.let { res ->
                                    scope.launch {
                                        FodmapBulkApp.container.dayPlanDao.insertFridgeItem(
                                            FridgeItemEntity(
                                                name = currentFood.nameEn,
                                                quantityGrams = grams,
                                                category = currentFood.category,
                                                risk = res.risk,
                                                notes = currentFood.notes
                                            )
                                        )
                                        actionMessage = "✓ Added ${grams}g ${currentFood.nameEn} to Fridge Inventory!"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Kitchen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("To Fridge")
                        }
                    }
                }

                // Log Directly to Day Plan Meal
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(text = "Log to Meal Plan Tracker:", fontWeight = FontWeight.Bold)

                            ExposedDropdownMenuBox(
                                expanded = mealTypeExpanded,
                                onExpandedChange = { mealTypeExpanded = !mealTypeExpanded }
                            ) {
                                OutlinedTextField(
                                    value = selectedMealType,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Select Meal") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = mealTypeExpanded) },
                                    modifier = Modifier
                                        .menuAnchor()
                                        .fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = mealTypeExpanded,
                                    onDismissRequest = { mealTypeExpanded = false }
                                ) {
                                    listOf("Breakfast", "Lunch", "Snack", "Dinner", "Post-Workout").forEach { type ->
                                        DropdownMenuItem(
                                            text = { Text(type) },
                                            onClick = {
                                                selectedMealType = type
                                                mealTypeExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    analysis?.let { res ->
                                        scope.launch {
                                            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                                            FodmapBulkApp.container.dayPlanDao.insertMeal(
                                                DayPlanMealEntity(
                                                    date = today,
                                                    mealType = selectedMealType,
                                                    foodName = currentFood.nameEn,
                                                    grams = grams,
                                                    calories = res.calories,
                                                    protein = res.protein,
                                                    carbs = res.carbs,
                                                    fat = res.fat,
                                                    stackingLoad = res.stackingLoad,
                                                    risk = res.risk
                                                )
                                            )
                                            actionMessage = "✓ Logged ${grams}g to $selectedMealType!"
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Default.Restaurant, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Log to $selectedMealType Tracker")
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun FoodListItemCard(
    food: FoodEntity,
    onClick: () -> Unit
) {
    val overallRisk = when {
        food.greenMaxGrams >= 100 -> FodmapRisk.GREEN
        food.greenMaxGrams in 21..99 -> FodmapRisk.AMBER
        else -> FodmapRisk.RED
    }

    val riskColor = when (overallRisk) {
        FodmapRisk.GREEN -> FodmapGreen
        FodmapRisk.AMBER -> FodmapAmber
        FodmapRisk.RED -> FodmapRed
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Risk indicator pill
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(riskColor)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = food.nameEn,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = riskColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = when (overallRisk) {
                                FodmapRisk.GREEN -> "Safe: ≤${food.greenMaxGrams}g"
                                FodmapRisk.AMBER -> "Amber: ≤${food.amberMaxGrams}g"
                                FodmapRisk.RED -> "High Trigger"
                            },
                            color = riskColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                food.nameFr?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${food.caloriesPer100g.toInt()} kcal | P: ${food.proteinPer100g}g | C: ${food.carbsPer100g}g | F: ${food.fatPer100g}g",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = food.category,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = "Subgroup: ${food.primaryFodmapSubgroup}",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MacroStatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
