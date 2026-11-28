package com.fodmapbulk.app.ui.grocery

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.data.local.FridgeItemEntity
import com.fodmapbulk.app.data.local.GroceryItemEntity
import com.fodmapbulk.app.domain.engine.FodmapClassifier
import com.fodmapbulk.app.domain.model.FodmapRisk
import com.fodmapbulk.app.ui.theme.FodmapAmber
import com.fodmapbulk.app.ui.theme.FodmapGreen
import com.fodmapbulk.app.ui.theme.FodmapRed

@Composable
fun GroceryScreen(
    viewModel: GroceryViewModel = viewModel(
        factory = GroceryViewModel.Factory(
            groceryRepository = FodmapBulkApp.container.groceryRepository,
            mealPlanRepository = FodmapBulkApp.container.mealPlanRepository,
            dayPlanDao = FodmapBulkApp.container.dayPlanDao,
            foodDao = FodmapBulkApp.container.database.foodDao()
        )
    )
) {
    val uiState by viewModel.uiState.collectAsState()
    val items by viewModel.items.collectAsState()
    val groupedItems by viewModel.groupedItems.collectAsState()
    val fridgeItems by viewModel.fridgeItems.collectAsState()

    Scaffold(
        floatingActionButton = {
            if (uiState.selectedTab == 0) {
                FloatingActionButton(onClick = viewModel::openAddGroceryDialog) {
                    Icon(Icons.Default.Add, contentDescription = "Add Shopping Item")
                }
            } else if (uiState.selectedTab == 1) {
                FloatingActionButton(onClick = viewModel::openAddFridgeDialog) {
                    Icon(Icons.Default.Add, contentDescription = "Add Pantry Item")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Text(
                text = "Kitchen",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Two tabs: Shopping List | Pantry Inventory
            TabRow(selectedTabIndex = uiState.selectedTab) {
                Tab(
                    selected = uiState.selectedTab == 0,
                    onClick = { viewModel.selectTab(0) },
                    icon = { Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    text = { Text("Shopping (${items.size})", fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
                )
                Tab(
                    selected = uiState.selectedTab == 1,
                    onClick = { viewModel.selectTab(1) },
                    icon = { Icon(Icons.Default.Kitchen, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    text = { Text("Pantry (${fridgeItems.size})", fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
                )
            }

            // Notification banner
            uiState.notificationMessage?.let { msg ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (msg.contains("Pantry", ignoreCase = true) || msg.startsWith("✓"))
                            FodmapGreen.copy(alpha = 0.15f)
                        else
                            MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = viewModel::dismissNotification, modifier = Modifier.size(20.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            when (uiState.selectedTab) {
                0 -> ShoppingTab(
                    items = items,
                    groupedItems = groupedItems,
                    isGenerating = uiState.isGenerating,
                    onGenerateFromTomorrow = viewModel::generateFromTomorrowPlan,
                    onToggleBought = viewModel::toggleBought,
                    onDeleteItem = viewModel::deleteGroceryItem,
                    onClearBought = viewModel::clearBoughtGroceries
                )
                1 -> PantryTab(
                    fridgeItems = fridgeItems,
                    onDeleteItem = viewModel::deleteFridgeItem,
                    onUpdateQuantity = viewModel::updateFridgeItemQuantity
                )
            }
        }
    }

    if (uiState.showAddGroceryDialog) {
        AutoFodmapAddGroceryDialog(
            onDismiss = viewModel::closeAddGroceryDialog,
            onAdd = viewModel::addGroceryItem
        )
    }

    if (uiState.showAddFridgeDialog) {
        AutoFodmapAddPantryDialog(
            onDismiss = viewModel::closeAddFridgeDialog,
            onAdd = { name, grams -> viewModel.addFridgeItem(name, grams) }
        )
    }
}

@Composable
private fun ShoppingTab(
    items: List<GroceryItemEntity>,
    groupedItems: Map<String, List<GroceryItemEntity>>,
    isGenerating: Boolean,
    onGenerateFromTomorrow: () -> Unit,
    onToggleBought: (GroceryItemEntity) -> Unit,
    onDeleteItem: (GroceryItemEntity) -> Unit,
    onClearBought: () -> Unit
) {
    val totalEstimatedPrice = items.mapNotNull { it.estimatedPrice }.sum()
    val boughtCount = items.count { it.isBought }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Shopping: $boughtCount / ${items.size} bought",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "⚡ Checking an item moves it into your Pantry.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (totalEstimatedPrice > 0) {
                                Text(
                                    text = "Est. Total: ${"%.1f".format(totalEstimatedPrice)} MAD",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (boughtCount > 0) {
                            TextButton(onClick = onClearBought) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clear Done", fontSize = 12.sp)
                            }
                        }
                    }

                    Button(
                        onClick = onGenerateFromTomorrow,
                        enabled = !isGenerating,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Aggregating Tomorrow's Plan...")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate from Tomorrow's Plan", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (items.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Your shopping list is empty.", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Tap 'Generate from Tomorrow's Plan' or the + button to add low-FODMAP items.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            groupedItems.forEach { (category, categoryItems) ->
                item(key = "header_$category") {
                    CategoryHeader(category = category, count = categoryItems.size)
                }

                items(categoryItems, key = { it.id }) { item ->
                    ShoppingItemRow(
                        item = item,
                        onToggleBought = { onToggleBought(item) },
                        onDelete = { onDeleteItem(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PantryTab(
    fridgeItems: List<FridgeItemEntity>,
    onDeleteItem: (FridgeItemEntity) -> Unit,
    onUpdateQuantity: (FridgeItemEntity, Int) -> Unit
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
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "❄️ Pantry Inventory (${fridgeItems.size} items)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "These ingredients are available in your kitchen. Coach builds daily plans strictly from your Pantry!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        if (fridgeItems.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Your Pantry is empty.", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Check off items in Shopping or tap the + button to add what you have.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(fridgeItems, key = { it.id }) { item ->
                PantryItemRow(
                    item = item,
                    onDelete = { onDeleteItem(item) },
                    onUpdateQuantity = { newGrams -> onUpdateQuantity(item, newGrams) }
                )
            }
        }
    }
}

@Composable
private fun CategoryHeader(category: String, count: Int) {
    val categoryIcon = when {
        category.contains("Butcher", ignoreCase = true) -> "🥩"
        category.contains("Produce", ignoreCase = true) -> "🥦"
        category.contains("Grains", ignoreCase = true) -> "🌾"
        category.contains("Nuts", ignoreCase = true) -> "🥜"
        category.contains("Dairy", ignoreCase = true) -> "🧀"
        else -> "🛒"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = "$categoryIcon $category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.width(6.dp))
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun ShoppingItemRow(
    item: GroceryItemEntity,
    onToggleBought: () -> Unit,
    onDelete: () -> Unit
) {
    val riskColor = when (item.risk) {
        FodmapRisk.GREEN -> FodmapGreen
        FodmapRisk.AMBER -> FodmapAmber
        FodmapRisk.RED -> FodmapRed
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleBought() },
        colors = CardDefaults.cardColors(
            containerColor = if (item.isBought)
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            else
                MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = item.isBought,
                onCheckedChange = { onToggleBought() }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (item.isBought) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (item.isBought) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.quantity,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    item.estimatedPrice?.let { price ->
                        Text(
                            text = "~${"%.1f".format(price)} MAD",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Surface(
                color = riskColor.copy(alpha = 0.15f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.padding(end = 6.dp)
            ) {
                Text(
                    text = item.risk.name,
                    color = riskColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }

            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun PantryItemRow(
    item: FridgeItemEntity,
    onDelete: () -> Unit,
    onUpdateQuantity: (Int) -> Unit
) {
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
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${item.quantityGrams}g • ${item.category}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                item.notes?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = riskColor.copy(alpha = 0.15f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Text(
                    text = item.risk.name,
                    color = riskColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }

            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Add Shopping item WITH AUTOMATIC FODMAP DETERMINATION!
 * No manual Green/Amber/Red choice: FODMAP level is automatically resolved.
 */
@Composable
private fun AutoFodmapAddGroceryDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, quantity: String, price: Double?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("100g") }
    var priceText by remember { mutableStateOf("") }

    val previewClassification = remember(name) {
        FodmapClassifier.classify(name)
    }

    val riskColor = when (previewClassification.risk) {
        FodmapRisk.GREEN -> FodmapGreen
        FodmapRisk.AMBER -> FodmapAmber
        FodmapRisk.RED -> FodmapRed
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Shopping Item", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name (e.g. Chicken, Oats, Bananas)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("Quantity (e.g. 500g, 1kg, 2 cans)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Estimated Price MAD (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                if (name.isNotBlank()) {
                    Surface(
                        color = riskColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "⚡ Auto-Assigned FODMAP: ${previewClassification.risk.name}",
                                fontWeight = FontWeight.Bold,
                                color = riskColor,
                                fontSize = 12.sp
                            )
                            Text(
                                text = previewClassification.clinicalReason,
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val price = priceText.toDoubleOrNull()
                        onAdd(name, quantity, price)
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Add to Shopping List")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Add Pantry item WITH AUTOMATIC FODMAP DETERMINATION!
 * No manual Green/Amber/Red choice: FODMAP level is automatically resolved.
 */
@Composable
private fun AutoFodmapAddPantryDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, grams: Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var gramsText by remember { mutableStateOf("250") }

    val previewClassification = remember(name) {
        FodmapClassifier.classify(name)
    }

    val riskColor = when (previewClassification.risk) {
        FodmapRisk.GREEN -> FodmapGreen
        FodmapRisk.AMBER -> FodmapAmber
        FodmapRisk.RED -> FodmapRed
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Item to Pantry", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name (e.g. Eggs, Peanut Butter, Rice)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it },
                    label = { Text("Quantity in Grams (e.g. 300)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                if (name.isNotBlank()) {
                    Surface(
                        color = riskColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "⚡ Auto-Assigned FODMAP: ${previewClassification.risk.name}",
                                fontWeight = FontWeight.Bold,
                                color = riskColor,
                                fontSize = 12.sp
                            )
                            Text(
                                text = previewClassification.clinicalReason,
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val grams = gramsText.toIntOrNull() ?: 200
                        onAdd(name, grams)
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Add to Pantry")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
