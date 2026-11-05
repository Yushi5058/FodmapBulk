package com.fodmapbulk.app.ui.lookup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.data.local.FridgeItemEntity
import com.fodmapbulk.app.data.local.GroceryItemEntity
import com.fodmapbulk.app.domain.model.FodmapRisk
import com.fodmapbulk.app.ui.theme.FodmapAmber
import com.fodmapbulk.app.ui.theme.FodmapGreen
import com.fodmapbulk.app.ui.theme.FodmapRed
import kotlinx.coroutines.launch

@Composable
fun LookupScreen(
    viewModel: LookupViewModel = viewModel(
        factory = LookupViewModel.Factory(FodmapBulkApp.container.foodRepository)
    )
) {
    val query by viewModel.query.collectAsState()
    val foods by viewModel.foods.collectAsState()
    val selected by viewModel.selectedFood.collectAsState()
    val grams by viewModel.grams.collectAsState()
    val analysis by viewModel.analysis.collectAsState()
    val scope = rememberCoroutineScope()
    var actionMessage by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Whole Foods & Scale",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = query,
            onValueChange = viewModel::setQuery,
            label = { Text("Search local foods") },
            modifier = Modifier.fillMaxWidth()
        )

        val currentFood = selected
        if (currentFood == null) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(foods, key = { it.id }) { food ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.selectFood(food) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(text = food.nameEn, fontWeight = FontWeight.SemiBold)
                            food.nameFr?.let { Text(text = it, style = MaterialTheme.typography.bodySmall) }
                            Text(
                                text = "${food.caloriesPer100g.toInt()} kcal / 100g - ${food.primaryFodmapSubgroup}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        } else {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = currentFood.nameEn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    currentFood.nameFr?.let { Text(text = it) }

                    Text(text = "Portion: $grams g")
                    Slider(
                        value = grams.toFloat(),
                        onValueChange = { viewModel.setGrams(it.toInt()) },
                        valueRange = 0f..2000f
                    )

                    OutlinedTextField(
                        value = grams.toString(),
                        onValueChange = { value ->
                            value.toIntOrNull()?.let { viewModel.setGrams(it) }
                        },
                        label = { Text("Grams") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    analysis?.let { result ->
                        val color = when (result.risk) {
                            FodmapRisk.GREEN -> FodmapGreen
                            FodmapRisk.AMBER -> FodmapAmber
                            FodmapRisk.RED -> FodmapRed
                        }
                        Text(
                            text = "Traffic light: ${result.risk}",
                            color = color,
                            fontWeight = FontWeight.Bold
                        )
                        Text(text = "Calories: ${"%.1f".format(result.calories)} kcal")
                        Text(text = "Protein: ${"%.1f".format(result.protein)} g")
                        Text(text = "Carbs: ${"%.1f".format(result.carbs)} g")
                        Text(text = "Fat: ${"%.1f".format(result.fat)} g")
                        Text(text = "FODMAP stacking load: ${"%.2f".format(result.stackingLoad)}")
                    }

                    if (actionMessage.isNotBlank()) {
                        Text(text = actionMessage, color = FodmapGreen, fontWeight = FontWeight.Bold)
                    }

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
                                        actionMessage = "Added to Grocery List!"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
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
                                        actionMessage = "Added to Fridge!"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("To Fridge")
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(onClick = {
                        actionMessage = ""
                        viewModel::clearSelection.invoke()
                    }) {
                        Text("Back to list")
                    }
                }
            }
        }
    }
}
