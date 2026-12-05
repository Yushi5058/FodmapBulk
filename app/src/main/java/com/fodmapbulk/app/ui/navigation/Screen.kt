package com.fodmapbulk.app.ui.navigation

sealed class Screen(val route: String, val title: String) {
    data object Chat : Screen("chat", "Coach")
    data object DayPlan : Screen("day_plan", "Plan")
    data object Grocery : Screen("grocery", "Kitchen")
    data object Scanner : Screen("database", "Database")
    data object Progress : Screen("progress", "Progress")
    data object Workout : Screen("workout", "GZCLP")
    data object Settings : Screen("profile", "Profile")
    data object Lookup : Screen("lookup", "Scale")
    data object Budget : Screen("budget", "Budget")
    data object Hub : Screen("hub", "Hub")
}
