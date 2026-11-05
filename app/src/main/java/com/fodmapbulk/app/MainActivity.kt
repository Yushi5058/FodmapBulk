package com.fodmapbulk.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fodmapbulk.app.ui.grocery.GroceryScreen
import com.fodmapbulk.app.ui.hub.HubScreen
import com.fodmapbulk.app.ui.lookup.LookupScreen
import com.fodmapbulk.app.ui.navigation.Screen
import com.fodmapbulk.app.ui.planner.DayPlanScreen
import com.fodmapbulk.app.ui.scanner.ScannerScreen
import com.fodmapbulk.app.ui.theme.FodmapBulkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FodmapBulkTheme {
                FodmapBulkAppContent()
            }
        }
    }
}

@Composable
private fun FodmapBulkAppContent() {
    val navController = rememberNavController()
    val items = listOf(
        Screen.Scanner,
        Screen.Lookup,
        Screen.DayPlan,
        Screen.Grocery,
        Screen.Hub
    )
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                items.forEach { screen ->
                    val icon = when (screen) {
                        Screen.Scanner -> Icons.Default.QrCodeScanner
                        Screen.Lookup -> Icons.Default.Search
                        Screen.DayPlan -> Icons.Default.Restaurant
                        Screen.Grocery -> Icons.Default.ShoppingCart
                        Screen.Hub -> Icons.Default.Psychology
                    }

                    NavigationBarItem(
                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = screen.title
                            )
                        },
                        label = { Text(screen.title) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Scanner.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Scanner.route) { ScannerScreen() }
            composable(Screen.Lookup.route) { LookupScreen() }
            composable(Screen.DayPlan.route) { DayPlanScreen() }
            composable(Screen.Grocery.route) { GroceryScreen() }
            composable(Screen.Hub.route) { HubScreen() }
        }
    }
}
