package com.fodmapbulk.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Spacing scale. Every padding / arrangement gap should use one of these
 * steps instead of inventing a new dp value per screen.
 */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

/** Fixed component sizes shared across screens. */
object Sizes {
    val iconSmall = 16.dp
    val iconMedium = 20.dp
    val iconLarge = 24.dp
    val touchTarget = 48.dp
    val cardCorner = 16.dp
    val chipCorner = 8.dp
    val progressTrack = 8.dp
}

val FodmapShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(Sizes.cardCorner),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/** Macro colours, deliberately distinct from the FODMAP traffic light. */
val MacroCalories = Color(0xFFFFB74D)
val MacroProtein = Color(0xFF64B5F6)
val MacroCarbs = Color(0xFFFFA94D)
val MacroFat = Color(0xFF9CCC65)
