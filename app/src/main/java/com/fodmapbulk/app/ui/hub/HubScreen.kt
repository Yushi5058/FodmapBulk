package com.fodmapbulk.app.ui.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.domain.sync.FodmapAtoZSyncManager
import com.fodmapbulk.app.ui.assistant.AssistantScreen
import com.fodmapbulk.app.ui.budget.BudgetScreen
import com.fodmapbulk.app.ui.theme.FodmapGreen
import kotlinx.coroutines.launch

@Composable
fun HubScreen() {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("AI Coach") },
                icon = { Icon(Icons.Default.Psychology, contentDescription = null) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Budget") },
                icon = { Icon(Icons.Default.AttachMoney, contentDescription = null) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("A to Z Sync") },
                icon = { Icon(Icons.Default.Sync, contentDescription = null) }
            )
        }

        when (selectedTab) {
            0 -> AssistantScreen()
            1 -> BudgetScreen()
            2 -> SyncTabContent()
        }
    }
}

@Composable
fun SyncTabContent() {
    val foodDao = FodmapBulkApp.container.database.foodDao()
    val scope = rememberCoroutineScope()
    var pasteData by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "FODMAP A To Z Sync & Data Backup",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Retrieve and merge food ratings from the 'FODMAP A To Z' app or import/export CSV & JSON backup files.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "1-Click FODMAP A To Z Database Merge",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Instantly sync verified grain, seed, and staple items from FODMAP A to Z registry into your local Room database.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                val sample = FodmapAtoZSyncManager.getSampleAtoZBackup()
                                val result = FodmapAtoZSyncManager.importJson(sample, foodDao)
                                statusMessage = result.message
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null)
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text("Sync FODMAP A to Z Verified Foods")
                    }
                }
            }
        }

        if (statusMessage.isNotBlank()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = statusMessage,
                        color = FodmapGreen,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Paste Backup Data (JSON or CSV)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = pasteData,
                        onValueChange = { pasteData = it },
                        label = { Text("Paste FODMAP A to Z CSV or JSON export") },
                        placeholder = { Text("Name,Category,Rating,Subgroup,GreenGrams\nor JSON array") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val trimmed = pasteData.trim()
                                    val result = if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
                                        FodmapAtoZSyncManager.importJson(trimmed, foodDao)
                                    } else {
                                        FodmapAtoZSyncManager.importCsv(trimmed, foodDao)
                                    }
                                    statusMessage = result.message
                                }
                            },
                            enabled = pasteData.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Import Data")
                        }

                        OutlinedButton(
                            onClick = {
                                pasteData = FodmapAtoZSyncManager.getSampleAtoZBackup()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Load Sample")
                        }
                    }
                }
            }
        }
    }
}
