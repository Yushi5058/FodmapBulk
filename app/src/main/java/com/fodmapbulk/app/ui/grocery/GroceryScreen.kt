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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.domain.model.FodmapRisk
import com.fodmapbulk.app.ui.components.SimpleMarkdownView
import com.fodmapbulk.app.ui.theme.FodmapAmber
import com.fodmapbulk.app.ui.theme.FodmapGreen
import com.fodmapbulk.app.ui.theme.FodmapRed

@Composable
fun GroceryScreen(
    viewModel: GroceryViewModel = viewModel(
        factory = GroceryViewModel.Factory(FodmapBulkApp.container.groceryDao)
    )
) {
    val uiState by viewModel.uiState.collectAsState()
    val items by viewModel.items.collectAsState()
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
                    text = { Text("Checklist (${items.size})") }
                )
                Tab(
                    selected = uiState.selectedTab == 1,
                    onClick = { viewModel.selectTab(1) },
                    text = { Text("Markdown Notes") }
                )
            }

            if (uiState.selectedTab == 0) {
                GroceryChecklistTab(
                    items = items,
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
    items: List<com.fodmapbulk.app.data.local.GroceryItemEntity>,
    onToggleBought: (com.fodmapbulk.app.data.local.GroceryItemEntity) -> Unit,
    onDeleteItem: (com.fodmapbulk.app.data.local.GroceryItemEntity) -> Unit,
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Shopping Progress: $boughtCount / ${items.size} items",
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
                            Icon(Icons.Default.DeleteSweep, contentDescription = null)
                            Spacer(modifier = Modifier.padding(2.dp))
                            Text("Clear Done")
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
                    Text("Your grocery list is empty.", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Tap the + button below to add low-FODMAP bulking groceries.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(items, key = { it.id }) { item ->
            val riskColor = when (item.risk) {
                FodmapRisk.GREEN -> FodmapGreen
                FodmapRisk.AMBER -> FodmapAmber
                FodmapRisk.RED -> FodmapRed
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleBought(item) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = item.isBought,
                        onCheckedChange = { onToggleBought(item) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            fontWeight = FontWeight.SemiBold,
                            color = if (item.isBought) Color.Gray else MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = item.quantity,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "• ${item.category}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (item.estimatedPrice != null) {
                                Text(
                                    text = "• ${item.estimatedPrice} MAD",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                    Text(
                        text = item.risk.name,
                        color = riskColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    IconButton(onClick = { onDeleteItem(item) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Gray)
                    }
                }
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
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isEditing) "Edit Markdown Note" else "Grocery Markdown Note",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row {
                if (isEditing) {
                    Button(onClick = onSaveNote) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.padding(2.dp))
                        Text("Save")
                    }
                } else {
                    OutlinedButton(onClick = onToggleEditing) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.padding(2.dp))
                        Text("Edit")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (isEditing) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { onEditorTextChanged("$editorText\n# ") },
                    modifier = Modifier.weight(1f)
                ) { Text("# H1") }
                OutlinedButton(
                    onClick = { onEditorTextChanged("$editorText\n- [ ] ") },
                    modifier = Modifier.weight(1f)
                ) { Text("Task") }
                OutlinedButton(
                    onClick = { onEditorTextChanged("$editorText\n- ") },
                    modifier = Modifier.weight(1f)
                ) { Text("Bullet") }
                OutlinedButton(
                    onClick = { onEditorTextChanged("$editorText **text** ") },
                    modifier = Modifier.weight(1f)
                ) { Text("Bold") }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = editorText,
                onValueChange = onEditorTextChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                label = { Text("Markdown content") },
                placeholder = { Text("# Grocery list\n- [ ] 2 kg Rice\n- [ ] 1 kg Chicken") }
            )
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (markdownContent.isBlank()) {
                        Text(
                            text = "No notes written yet. Tap 'Edit' above to write your markdown grocery list.",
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

@Composable
private fun AddGroceryItemDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, quantity: String, category: String, price: Double?, risk: FodmapRisk) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("1") }
    var category by remember { mutableStateOf("Carbs") }
    var priceText by remember { mutableStateOf("") }
    var risk by remember { mutableStateOf(FodmapRisk.GREEN) }

    val categories = listOf("Carbs", "Proteins", "Fats", "Pantry", "Produce")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Grocery Item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name (e.g. White Jasmine Rice)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { quantity = it },
                        label = { Text("Qty (e.g. 2 kg)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Price (MAD)") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("FODMAP Safety Level:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FodmapRisk.entries.forEach { r ->
                        val isSelected = risk == r
                        OutlinedButton(
                            onClick = { risk = r },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = r.name,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray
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
                        onAdd(name, quantity, category, priceText.toDoubleOrNull(), risk)
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Add to List")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
