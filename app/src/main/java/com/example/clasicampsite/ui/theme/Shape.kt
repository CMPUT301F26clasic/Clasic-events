/**
 * Purpose: The app's corner shapes from the Campsite design: round cards and photos, with
 * pill-shaped buttons and chips.
 * Outstanding issues: None.
 */
package com.example.clasicampsite.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** corner sizes used by Material components across the app */
val CampsiteShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)
