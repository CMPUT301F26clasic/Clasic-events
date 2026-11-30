package com.example.clasicampsite.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** the extra Campsite colours that Material's colour scheme has no slot for */
data class CampsiteColors(
    val line: Color,
    val muted: Color,
    val faint: Color,
    val star: Color,
    val highlightSoft: Color,
    val onHighlightSoft: Color,
    val tealSoft: Color,
    val onTealSoft: Color,
    val dangerSoft: Color,
    val onDangerSoft: Color,
    val highlight: Color,
    val onHighlight: Color,

)


val LightCampsiteColors = CampsiteColors(
    line = CampLine,
    muted = CampMuted,
    faint = CampFaint,
    star = CampPinkDeep,
    highlight = CampPink,
    onHighlight = CampOnPink,
    highlightSoft = CampPinkSoft,
    onHighlightSoft = CampPinkSoftInk,
    tealSoft = CampTealSoft,
    onTealSoft = CampTealSoftInk,
    dangerSoft = CampRedSoft,
    onDangerSoft = CampRedSoftInk,
)

val DarkCampsiteColors = CampsiteColors(
    line = Color(0xFF3A3A40),
    muted = Color(0xFFB0B5BA),
    faint = Color(0xFF8E9699),
    star = CampPink,
    highlight = CampPink,
    onHighlight = CampOnPink,
    highlightSoft = Color(0xFF4A2530),
    onHighlightSoft = CampPink,
    tealSoft = Color(0xFF123A3A),
    onTealSoft = Color(0xFF9FDAD6),
    dangerSoft = Color(0xFF4A1F22),
    onDangerSoft = Color(0xFFF2B8BA),
)

/** protanopia and deuteranopia: blue and orange instead of pink and red */
val ColorBlindCampsiteColors = LightCampsiteColors.copy(
    star = ColorBlindAmber,
    highlightSoft = ColorBlindOrangeSoft,
    onHighlightSoft = ColorBlindOrangeSoftInk,
    tealSoft = ColorBlindBlueSoft,
    onTealSoft = ColorBlindBlueSoftInk,
    dangerSoft = ColorBlindVermillionSoft,
    onDangerSoft = ColorBlindVermillionSoftInk,
)

/** tritanopia: teal and red */
val TritanCampsiteColors = LightCampsiteColors.copy(
    tealSoft = TritanTealSoft,
    onTealSoft = TritanTealSoftInk,
)

val LocalCampsiteColors = staticCompositionLocalOf { LightCampsiteColors }

/** use as CampsiteTheme.colors.muted anywhere inside the theme */
object CampsiteTheme {
    val colors: CampsiteColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCampsiteColors.current
}