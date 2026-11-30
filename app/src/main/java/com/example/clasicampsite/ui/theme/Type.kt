/**
 * Purpose: The app's text styles, using the Plus Jakarta Sans font from the Campsite design.
 * Headings are bold and slightly tight; body text is regular.
 * Outstanding issues: None.
 */
package com.example.clasicampsite.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.clasicampsite.R

/** Plus Jakarta Sans, bundled in res/font (SIL Open Font License) */
val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
)

/** the default Material styles, all switched to Plus Jakarta Sans */
private val base = Typography()

/**
 * Copies a Material style onto Plus Jakarta Sans.
 *
 * @param style the Material style to copy
 * @param weight the font weight to use
 * @param tight whether to pull the letters slightly closer, as the design does for headings
 * @return the new text style
 */
private fun jakarta(style: TextStyle, weight: FontWeight, tight: Boolean = false): TextStyle =
    style.copy(
        fontFamily = PlusJakartaSans,
        fontWeight = weight,
        letterSpacing = if (tight) (-0.02).em else style.letterSpacing,
    )

/** the app's text styles */
val Typography = Typography(
    displayLarge = jakarta(base.displayLarge, FontWeight.Bold, tight = true),
    displayMedium = jakarta(base.displayMedium, FontWeight.Bold, tight = true),
    displaySmall = jakarta(base.displaySmall, FontWeight.Bold, tight = true),
    headlineLarge = jakarta(base.headlineLarge, FontWeight.Bold, tight = true),
    headlineMedium = jakarta(base.headlineMedium.copy(fontSize = 28.sp, lineHeight = 34.sp), FontWeight.Bold, tight = true),
    headlineSmall = jakarta(base.headlineSmall.copy(fontSize = 24.sp, lineHeight = 30.sp), FontWeight.Bold, tight = true),
    titleLarge = jakarta(base.titleLarge.copy(fontSize = 18.sp, lineHeight = 24.sp), FontWeight.Bold, tight = true),
    titleMedium = jakarta(base.titleMedium.copy(fontSize = 16.sp, lineHeight = 22.sp), FontWeight.SemiBold),
    titleSmall = jakarta(base.titleSmall.copy(fontSize = 15.sp, lineHeight = 20.sp), FontWeight.SemiBold),
    bodyLarge = jakarta(base.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp), FontWeight.Normal),
    bodyMedium = jakarta(base.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp), FontWeight.Normal),
    bodySmall = jakarta(base.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp), FontWeight.Normal),
    labelLarge = jakarta(base.labelLarge.copy(fontSize = 14.sp, letterSpacing = 0.sp), FontWeight.SemiBold),
    labelMedium = jakarta(base.labelMedium.copy(fontSize = 12.sp, letterSpacing = 0.sp), FontWeight.SemiBold),

    labelSmall = jakarta(base.labelSmall.copy(fontSize = 11.sp, letterSpacing = 0.sp), FontWeight.Medium),
)
