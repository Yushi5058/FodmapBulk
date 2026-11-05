package com.fodmapbulk.app.ui.hub

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import com.fodmapbulk.app.ui.assistant.AssistantScreen
import com.fodmapbulk.app.ui.budget.BudgetScreen
import com.fodmapbulk.app.ui.settings.SettingsScreen

@Composable
fun HubScreen() {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("AI Coach", fontSize = 12.sp) },
                icon = { Icon(Icons.Default.Psychology, contentDescription = null) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Budget", fontSize = 12.sp) },
                icon = { Icon(Icons.Default.AttachMoney, contentDescription = null) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Settings & TDEE", fontSize = 12.sp) },
                icon = { Icon(Icons.Default.Settings, contentDescription = null) }
            )
        }

        when (selectedTab) {
            0 -> AssistantScreen()
            1 -> BudgetScreen()
            2 -> SettingsScreen()
        }
    }
}
