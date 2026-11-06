package com.fodmapbulk.app.ui.navigation

sealed class Screen(val route: String, val title: String) {
    data object Chat : Screen("chat", "AI Coach")
    data object Scanner : Screen("scanner", "Scanner")
    data object DayPlan : Screen("day_plan", "Meal Plan")
    data object Grocery : Screen("grocery", "Grocery")
    data object Lookup : Screen("lookup", "Foods & Scale")
    data object Settings : Screen("settings", "Settings")
    data object Budget : Screen("budget", "Budget")
    data object Hub : Screen("hub", "Hub")
}
