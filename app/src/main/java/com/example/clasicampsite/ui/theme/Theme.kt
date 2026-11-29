
/**
 * Purpose: The app's Material theme. Uses the teal and pink look from the mockups, or the
 * colour blind schemes picked on the Profile screen. Also paints the page background and
 * rounds the corners of cards, buttons and text fields like the mockups.
 * Outstanding issues: Phone dark mode is ignored so the app always matches the mockups. Set
 * FOLLOW_SYSTEM_DARK_MODE to true to bring it back.
 */
package com.example.clasicampsite.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** true = follow the phone's dark mode, false = always use the mockup look */
private const val FOLLOW_SYSTEM_DARK_MODE = false

// Colours from the mockups (kept here so Color.kt doesn't need to change)
private val MockTeal = Color(0xFF0F766E)
private val MockTealLight = Color(0xFFD5EEEB)
private val MockBlush = Color(0xFFFFF3F5)
private val MockPink = Color(0xFFF4A6BD)
private val MockPinkLight = Color(0xFFFBDDE4)
private val MockCrimson = Color(0xFF9B1C48)
private val MockErrorRed = Color(0xFFA4242D)
private val MockErrorLight = Color(0xFFF6E0E0)
private val MockInk = Color(0xFF1F2A2A)
private val MockMuted = Color(0xFF6B7272)
private val MockOutline = Color(0xFFF0D5DB)

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80,
    background = Color(0xFF1C1B1F),
    surface = Color(0xFF1C1B1F),
    onBackground = Color.White,
    onSurface = Color.White
)

/** The default look: teal buttons, blush page, white cards, pink accents. */
private val MockupColorScheme = lightColorScheme(
    primary = MockTeal,
    onPrimary = Color.White,
    primaryContainer = MockTealLight,
    onPrimaryContainer = MockTeal,
    secondary = MockPink,
    onSecondary = MockCrimson,
    secondaryContainer = MockPinkLight,
    onSecondaryContainer = MockCrimson,
    tertiary = MockCrimson,
    background = MockBlush,
    onBackground = MockInk,
    surface = Color.White,
    onSurface = MockInk,
    surfaceVariant = MockBlush,
    onSurfaceVariant = MockMuted,
    outline = MockOutline,
    outlineVariant = MockOutline,
    error = MockErrorRed,
    onError = Color.White,
    errorContainer = MockErrorLight,
    onErrorContainer = MockErrorRed,
    // Cards use these, so they come out white like the mockups
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
)

/**
 * builds a color blind scheme with the same blush page and white cards as the mockups. Only the
 * button (primary) and error colors change, picked so each type of color blindness can tell
 * them apart.
 */
private fun colorBlindScheme(darkTheme: Boolean, primary: Color, error: Color) =
    if (darkTheme) {
        darkColorScheme(
            primary = primary,
            onPrimary = Color.Black,
            secondary = primary,
            tertiary = primary,
            error = error,
            background = Color(0xFF1C1B1F),
            surface = Color(0xFF1C1B1F),
            onBackground = Color.White,
            onSurface = Color.White
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = lerp(Color.White, primary, 0.15f),
            onPrimaryContainer = primary,
            secondary = primary,
            secondaryContainer = lerp(Color.White, primary, 0.15f),
            tertiary = primary,
            background = MockBlush,
            onBackground = MockInk,
            surface = Color.White,
            onSurface = MockInk,
            surfaceVariant = MockBlush,
            onSurfaceVariant = MockMuted,
            outline = MockOutline,
            outlineVariant = MockOutline,
            error = error,
            onError = Color.White,
            errorContainer = lerp(Color.White, error, 0.15f),
            onErrorContainer = error,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color.White,
            surfaceContainer = Color.White,
            surfaceContainerHigh = Color.White,
            surfaceContainerHighest = Color.White,
        )
    }

/** Rounder corners like the mockups: big rounded cards and pill-shaped text fields. */
private val MockupShapes = Shapes(
    extraSmall = RoundedCornerShape(28.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Bolder headings like the mockups, built on the styles in Type.kt. */
private val MockupTypography = Typography.copy(
    headlineLarge = Typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
    headlineMedium = Typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = Typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = Typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = Typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
)

/**
 * The app's theme. It picks the colours for the chosen colour blind mode.
 *
 * @param darkTheme whether the phone is in dark mode
 * @param dynamicColor whether to use the phone's wallpaper colours on Android 12+
 * @param colorMode the colour blind mode picked on the Profile screen
 * @param content the screens shown inside the theme
 */
@Composable
fun ClasiCampsiteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    /** color blind mode picked on the Profile screen */
    colorMode: String = "regular",
    content: @Composable () -> Unit
) {
    val useDark = darkTheme && FOLLOW_SYSTEM_DARK_MODE

    val colorScheme = when {
        /** red-blind people see reds as dark, so errors are orange instead */
        colorMode == "protanopia" ->
            if (useDark) colorBlindScheme(true, ColorBlindSkyBlue, ColorBlindOrange)
            else colorBlindScheme(false, ColorBlindBlue, ColorBlindAmber)
        /** for green-blind people, blue and orange-red are the easiest pair to tell apart */
        colorMode == "deuteranopia" ->
            if (useDark) colorBlindScheme(true, ColorBlindSkyBlue, ColorBlindVermillion)
            else colorBlindScheme(false, ColorBlindBlue, ColorBlindVermillion)
        /** blue-blind people mix up blue/green but see red well, so teal and red */
        colorMode == "tritanopia" ->
            if (useDark) colorBlindScheme(true, TritanTealLight, TritanRedLight)
            else colorBlindScheme(false, TritanTeal, TritanRed)
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        useDark -> DarkColorScheme
        else -> MockupColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MockupTypography,
        shapes = MockupShapes,
    ) {
        /** paints the page background so every screen gets it without changing its file */
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colorScheme.background,
            content = content
        )
    }
}
