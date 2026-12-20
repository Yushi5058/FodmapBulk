package com.fodmapbulk.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fodmapbulk.app.ui.budget.BudgetScreen
import com.fodmapbulk.app.ui.chat.AssistantScreen
import com.fodmapbulk.app.ui.grocery.GroceryScreen
import com.fodmapbulk.app.ui.hub.HubScreen
import com.fodmapbulk.app.ui.lookup.LookupScreen
import com.fodmapbulk.app.ui.navigation.Screen
import com.fodmapbulk.app.ui.planner.DayPlanScreen
import com.fodmapbulk.app.ui.progress.ProgressScreen
import com.fodmapbulk.app.ui.scanner.ScannerScreen
import com.fodmapbulk.app.ui.settings.SettingsScreen
import com.fodmapbulk.app.ui.workout.WorkoutScreen
import com.fodmapbulk.app.ui.theme.FodmapBulkTheme
import com.fodmapbulk.app.ui.theme.FodmapGreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FodmapBulkTheme {
                FodmapBulkAppContent()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FodmapBulkAppContent() {
    val navController = rememberNavController()
    // Material 3 allows 3-5 bottom destinations; Profile lives in the app bar.
    val bottomNavItems = listOf(
        Screen.Chat,
        Screen.DayPlan,
        Screen.Grocery,
        Screen.Scanner,
        Screen.Progress
    )
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "FodmapBulk",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = FodmapGreen.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Low FODMAP",
                                color = FodmapGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = {
                        navController.navigate(Screen.Workout.route) { launchSingleTop = true }
                    }) {
                        Icon(
                            imageVector = Icons.Default.FitnessCenter,
                            contentDescription = "GZCLP Workout",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = {
                        navController.navigate(Screen.Budget.route) { launchSingleTop = true }
                    }) {
                        Icon(
                            imageVector = Icons.Default.AttachMoney,
                            contentDescription = "Budget",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = {
                        navController.navigate(Screen.Settings.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Profile",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar {
                bottomNavItems.forEach { screen ->
                    val icon = when (screen) {
                        Screen.Chat -> Icons.Default.Psychology
                        Screen.DayPlan -> Icons.Default.Restaurant
                        Screen.Grocery -> Icons.Default.Kitchen
                        Screen.Scanner -> Icons.Default.QrCodeScanner
                        Screen.Progress -> Icons.Default.ShowChart
                        Screen.Settings -> Icons.Default.Person
                        else -> Icons.Default.Psychology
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
                                contentDescription = screen.title,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = {
                            Text(
                                text = screen.title,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Chat.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(Screen.Chat.route) { AssistantScreen() }
            composable(Screen.Scanner.route) { ScannerScreen() }
            composable(Screen.DayPlan.route) { DayPlanScreen() }
            composable("plan") { DayPlanScreen() }
            composable(Screen.Grocery.route) { GroceryScreen() }
            composable(Screen.Lookup.route) { LookupScreen() }
            composable(Screen.Progress.route) { ProgressScreen() }
            composable(Screen.Workout.route) {
                WorkoutScreen(onBack = { navController.popBackStack() })
            }
            composable(Screen.Settings.route) { SettingsScreen() }
            composable(Screen.Budget.route) {
                BudgetScreen(onBack = { navController.popBackStack() })
            }
            composable(Screen.Hub.route) { HubScreen() }
        }
    }
}
