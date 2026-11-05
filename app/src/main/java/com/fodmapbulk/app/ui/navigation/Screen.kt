package com.fodmapbulk.app.ui.navigation

sealed class Screen(val route: String, val title: String) {
    data object Scanner : Screen("scanner", "Scanner")
    data object Lookup : Screen("lookup", "Food & Scale")
    data object DayPlan : Screen("day_plan", "Day Plan")
    data object Grocery : Screen("grocery", "Grocery")
    data object Hub : Screen("hub", "Coach & Hub")
}
