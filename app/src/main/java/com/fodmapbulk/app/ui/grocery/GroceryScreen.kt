package com.fodmapbulk.app.ui.grocery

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.data.local.GroceryItemEntity
import com.fodmapbulk.app.domain.model.FodmapRisk
import com.fodmapbulk.app.ui.components.SimpleMarkdownView
import com.fodmapbulk.app.ui.theme.FodmapAmber
import com.fodmapbulk.app.ui.theme.FodmapGreen
import com.fodmapbulk.app.ui.theme.FodmapRed

@Composable
fun GroceryScreen(
    viewModel: GroceryViewModel = viewModel(
        factory = GroceryViewModel.Factory(
            groceryRepository = FodmapBulkApp.container.groceryRepository,
            mealPlanRepository = FodmapBulkApp.container.mealPlanRepository,
            dao = FodmapBulkApp.container.groceryDao
        )
    )
) {
    val uiState by viewModel.uiState.collectAsState()
    val items by viewModel.items.collectAsState()
    val groupedItems by viewModel.groupedItems.collectAsState()
    val note by viewModel.note.collectAsState()

    var noteEditorText by remember(note?.markdownContent) {
        mutableStateOf(note?.markdownContent.orEmpty())
    }

    Scaffold(
        floatingActionButton = {
            if (uiState.selectedTab == 0) {
                FloatingActionButton(onClick = viewModel::openAddItemDialog) {
                    Icon(Icons.Default.Add, contentDescription = "Add Grocery Item")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = uiState.selectedTab) {
                Tab(
                    selected = uiState.selectedTab == 0,
                    onClick = { viewModel.selectTab(0) },
                    text = { Text("Checklist (${items.size})", fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = uiState.selectedTab == 1,
                    onClick = { viewModel.selectTab(1) },
                    text = { Text("Markdown Notes", fontWeight = FontWeight.SemiBold) }
                )
            }

            if (uiState.selectedTab == 0) {
                GroceryChecklistTab(
                    items = items,
                    groupedItems = groupedItems,
                    isGenerating = uiState.isGenerating,
                    generateMessage = uiState.generateMessage,
                    onDismissMessage = viewModel::dismissMessage,
                    onGenerateFromTomorrow = viewModel::generateFromTomorrowPlan,
                    onToggleBought = viewModel::toggleBought,
                    onDeleteItem = viewModel::deleteItem,
                    onClearBought = viewModel::clearBought
                )
            } else {
                GroceryMarkdownTab(
                    markdownContent = note?.markdownContent.orEmpty(),
                    isEditing = uiState.isEditingNote,
                    editorText = noteEditorText,
                    onEditorTextChanged = { noteEditorText = it },
                    onToggleEditing = { viewModel.setEditingNote(!uiState.isEditingNote) },
                    onSaveNote = { viewModel.saveNote(noteEditorText) }
                )
            }
        }
    }

    if (uiState.showAddItemDialog) {
        AddGroceryItemDialog(
            onDismiss = viewModel::closeAddItemDialog,
            onAdd = viewModel::addItem
        )
    }
}

@Composable
private fun GroceryChecklistTab(
    items: List<GroceryItemEntity>,
    groupedItems: Map<String, List<GroceryItemEntity>>,
    isGenerating: Boolean,
    generateMessage: String?,
    onDismissMessage: () -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Generation & Summary Banner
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
                                text = "Shopping Progress: $boughtCount / ${items.size} items",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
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
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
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

        // Notification Banner
        if (generateMessage != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (generateMessage.startsWith("✅"))
                            FodmapGreen.copy(alpha = 0.15f)
                        else
                            MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = generateMessage,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissMessage, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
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
                    Text("Your grocery list is empty.", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Tap 'Generate from Tomorrow's Plan' or the + button below to add low-FODMAP bulking items.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            // Grouped Category Sections
            groupedItems.forEach { (category, categoryItems) ->
                item(key = "header_$category") {
                    CategoryHeader(category = category, count = categoryItems.size)
                }

                items(categoryItems, key = { it.id }) { item ->
                    GroceryItemRow(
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
private fun GroceryItemRow(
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
private fun GroceryMarkdownTab(
    markdownContent: String,
    isEditing: Boolean,
    editorText: String,
    onEditorTextChanged: (String) -> Unit,
    onToggleEditing: () -> Unit,
    onSaveNote: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isEditing) "Edit Grocery Notes" else "Grocery Markdown Notes",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isEditing) {
                    Button(onClick = onSaveNote) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save")
                    }
                }
                OutlinedButton(onClick = onToggleEditing) {
                    Icon(
                        if (isEditing) Icons.Default.Visibility else Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isEditing) "Preview" else "Edit")
                }
            }
        }

        if (isEditing) {
            OutlinedTextField(
                value = editorText,
                onValueChange = onEditorTextChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                placeholder = {
                    Text(
                        "# Monash Shopping Checklist\n" +
                                "- [ ] 500g Chicken Breast (Butcher)\n" +
                                "- [ ] 1kg Potatoes (Market)\n" +
                                "- [ ] 500g Rolled Oats (Pantry)\n" +
                                "- [ ] 1 Jar 100% Peanut Butter\n" +
                                "- [ ] 200g Aged Cheddar (Lactose-free)"
                    )
                }
            )
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (markdownContent.isBlank()) {
                        Text(
                            text = "No notes recorded yet. Tap 'Edit' to write Markdown grocery notes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        SimpleMarkdownView(markdown = markdownContent)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddGroceryItemDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, quantity: String, category: String, price: Double?, risk: FodmapRisk) -> Unit
) {
    val categories = listOf(
        "Butcher / Meat & Protein",
        "Produce (Vegetables & Fruits)",
        "Dry Goods & Grains",
        "Roaster / Nuts, Seeds & Oils",
        "Dairy & Hard Cheeses",
        "General"
    )

    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("100g") }
    var selectedCategory by remember { mutableStateOf(categories[0]) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var priceText by remember { mutableStateOf("") }
    var selectedRisk by remember { mutableStateOf(FodmapRisk.GREEN) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Low-FODMAP Item", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name (e.g. Chicken Breast)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("Quantity (e.g. 500g, 2 cans)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedCategory,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    selectedCategory = cat
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Estimated Price MAD (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text("FODMAP Risk Level:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FodmapRisk.entries.forEach { risk ->
                        val isSelected = selectedRisk == risk
                        val chipColor = when (risk) {
                            FodmapRisk.GREEN -> FodmapGreen
                            FodmapRisk.AMBER -> FodmapAmber
                            FodmapRisk.RED -> FodmapRed
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) chipColor else chipColor.copy(alpha = 0.15f),
                            modifier = Modifier
                                .clickable { selectedRisk = risk }
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            Text(
                                text = risk.name,
                                color = if (isSelected) Color.White else chipColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
                        onAdd(name, quantity, selectedCategory, price, selectedRisk)
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Add to List")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
