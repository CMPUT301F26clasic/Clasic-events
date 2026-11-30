/**
 * Purpose: The app's Material theme from the Campsite design. It builds the normal look and the
 * colour blind looks (protanopia, deuteranopia, tritanopia), and gives screens the few extra
 * design colours Material doesn't have, such as the star and highlight pill colours.
 * Outstanding issues: The design has no dark mode, so the app always uses the light look.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic): "Make the theme colours match with the mockups" (AI_Usage.md Claude #6)
 * - Claude (Anthropic), 2026-11-27: Colour blind mode (WOW factor) (AI_Usage.md Claude #23)
 * - Claude (Anthropic), 2026-11-30: "Fix unresolved references in the theme and CampsiteTheme
 *   colours" (AI_Usage.md Claude #33)
 */
package com.example.clasicampsite.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Design colours that don't fit a Material colour role.
 *
 * @property highlight pill colour for "You won" and "Lottery open"
 * @property onHighlight text on [highlight]
 * @property highlightSoft background of highlight cards
 * @property onHighlightSoft text on [highlightSoft]
 * @property star colour of rating stars and small accent icons
 * @property muted secondary text such as locations and dates
 * @property line thin borders and dividers
 * @property photoPlaceholder colour behind a campsite with no photo
 * @property neutral background of neutral pills such as "Completed"
 * @property onNeutral text on [neutral]
 */
@Immutable
data class CampsiteColors(
    val highlight: Color,
    val onHighlight: Color,
    val highlightSoft: Color,
    val onHighlightSoft: Color,
    val star: Color,
    val muted: Color,
    val line: Color,
    val photoPlaceholder: Color,
    val neutral: Color,
    val onNeutral: Color,
)

/** extra colours for the normal look */
private val NormalExtras = CampsiteColors(
    highlight = CampPink,
    onHighlight = CampOnPink,
    highlightSoft = CampPinkSoft,
    onHighlightSoft = CampPinkSoftInk,
    star = CampPinkDeep,
    muted = CampMuted,
    line = CampLine,
    photoPlaceholder = CampCardTint,
    neutral = CampNeutral,
    onNeutral = CampNeutralInk,
)

/** extra colours for protanopia and deuteranopia: orange highlights instead of pink */
private val BlueOrangeExtras = NormalExtras.copy(
    highlight = ColorBlindOrange,
    onHighlight = ColorBlindOnOrange,
    highlightSoft = ColorBlindOrangeSoft,
    onHighlightSoft = ColorBlindOrangeSoftInk,
    star = ColorBlindAmber,
    photoPlaceholder = ColorBlindBlueSoft,
)

/** lets any screen read the extra colours through [CampsiteTheme.colors] */
val LocalCampsiteColors = staticCompositionLocalOf { NormalExtras }

/** Shortcut for the extra design colours of the current look. */
object CampsiteTheme {
    /** the extra colours for the look that is showing now */
    val colors: CampsiteColors
        @Composable get() = LocalCampsiteColors.current
}

/**
 * Builds a Material colour scheme on the design's pink background and white cards. Only the
 * button colour and the cancel/reject colour change between looks.
 *
 * @param primary colour for buttons, links and the selected tab
 * @param primarySoft pale version of [primary] behind selected chips
 * @param onPrimarySoft text on [primarySoft]
 * @param error colour for cancel, reject and remove
 * @param errorSoft pale version of [error] behind "Cancelled" pills
 * @param onErrorSoft text on [errorSoft]
 * @param accent colour for stars and small icons
 * @param accentSoft background of highlight cards
 * @param onAccentSoft text on [accentSoft]
 * @return the colour scheme for MaterialTheme
 */
private fun campsiteScheme(
    primary: Color,
    primarySoft: Color,
    onPrimarySoft: Color,
    error: Color,
    errorSoft: Color,
    onErrorSoft: Color,
    accent: Color,
    accentSoft: Color,
    onAccentSoft: Color,
): ColorScheme = lightColorScheme(
    primary = primary,
    onPrimary = Color.White,
    primaryContainer = primarySoft,
    onPrimaryContainer = onPrimarySoft,
    secondary = primary,
    onSecondary = Color.White,
    secondaryContainer = primarySoft,
    onSecondaryContainer = onPrimarySoft,
    tertiary = accent,
    onTertiary = Color.White,
    tertiaryContainer = accentSoft,
    onTertiaryContainer = onAccentSoft,
    error = error,
    onError = Color.White,
    errorContainer = errorSoft,
    onErrorContainer = onErrorSoft,
    background = CampBackground,
    onBackground = CampInk,
    surface = CampCard,
    onSurface = CampInk,
    surfaceVariant = CampNeutral,
    onSurfaceVariant = CampMuted,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = CampCard,
    surfaceContainerLow = CampCard,
    surfaceContainer = CampCard,
    surfaceContainerHigh = CampCard,
    surfaceContainerHighest = CampCard,
    outline = CampFaint,
    outlineVariant = CampLine,
)

/** the normal look: teal buttons, pink highlights, red only for cancel */
private val NormalScheme = campsiteScheme(
    CampTeal, CampTealSoft, CampTealSoftInk,
    CampRed, CampRedSoft, CampRedSoftInk,
    CampPinkDeep, CampPinkSoft, CampPinkSoftInk,
)

/**
 * The app's theme. It picks the colours for the chosen colour blind mode, the Plus Jakarta Sans
 * text styles and the rounded shapes.
 *
 * @param darkTheme kept so older calls still compile; the design has no dark mode so it is ignored
 * @param dynamicColor kept so older calls still compile; wallpaper colours are not used
 * @param colorMode the colour blind mode picked on the Profile screen
 * @param content the screens shown inside the theme
 */
@Composable
fun ClasiCampsiteTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    colorMode: String = "regular",
    content: @Composable () -> Unit
) {
    val colorScheme = when (colorMode) {
        /** red-blind people see reds as dark, so buttons are blue and errors a bright vermillion */
        "protanopia" -> campsiteScheme(
            ColorBlindBlue, ColorBlindBlueSoft, ColorBlindBlueSoftInk,
            ColorBlindVermillion, ColorBlindVermillionSoft, ColorBlindVermillionSoftInk,
            ColorBlindAmber, ColorBlindOrangeSoft, ColorBlindOrangeSoftInk,
        )
        /** for green-blind people, blue and orange are the easiest pair to tell apart */
        "deuteranopia" -> campsiteScheme(
            ColorBlindBlue, ColorBlindBlueSoft, ColorBlindBlueSoftInk,
            ColorBlindVermillion, ColorBlindVermillionSoft, ColorBlindVermillionSoftInk,
            ColorBlindAmber, ColorBlindOrangeSoft, ColorBlindOrangeSoftInk,
        )
        /** blue-blind people mix up blue/green but see red and pink well, so teal and red */
        "tritanopia" -> campsiteScheme(
            TritanTeal, TritanTealSoft, TritanTealSoftInk,
            TritanRed, CampRedSoft, CampRedSoftInk,
            CampPinkDeep, CampPinkSoft, CampPinkSoftInk,
        )
        else -> NormalScheme
    }
    val extras = when (colorMode) {
        "protanopia", "deuteranopia" -> BlueOrangeExtras
        else -> NormalExtras
    }

    CompositionLocalProvider(LocalCampsiteColors provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = CampsiteShapes,
            content = content
        )
    }
}
