package com.fodmapbulk.app.ui.navigation

sealed class Screen(val route: String, val title: String) {
    data object Chat : Screen("chat", "AI Coach")
    data object DayPlan : Screen("day_plan", "Meal Plan")
    data object Grocery : Screen("grocery", "Grocery & Fridge")
    data object Scanner : Screen("scanner", "Foods & Scanner")
    data object Settings : Screen("settings", "Profile & Settings")
    data object Lookup : Screen("lookup", "Foods & Scale")
    data object Budget : Screen("budget", "Budget")
    data object Hub : Screen("hub", "Hub")
}
