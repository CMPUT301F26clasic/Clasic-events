/**
 * Purpose: The app's colours from the Campsite design: teal buttons, pink highlights and a soft
 * pink background, plus the colour blind safe sets for protanopia, deuteranopia and tritanopia
 * (colour blind mode).
 * Outstanding issues: None.
 */
package com.example.clasicampsite.ui.theme

import androidx.compose.ui.graphics.Color

/** soft pink page background */
val CampBackground = Color(0xFFFFF5F6)
/** white cards, top bars and the bottom bar */
val CampCard = Color(0xFFFFFFFF)
/** light pink for map and photo placeholders */
val CampCardTint = Color(0xFFFBE3E8)
/** thin borders and dividers */
val CampLine = Color(0xFFF2D2DA)
/** main text */
val CampInk = Color(0xFF1E2A2C)
/** secondary text such as locations and dates */
val CampMuted = Color(0xFF59626A)
/** placeholder and disabled text */
val CampFaint = Color(0xFF8E9699)

/** teal for buttons, links and the selected tab */
val CampTeal = Color(0xFF0F7373)
/** pale teal behind selected chips and "Active" pills */
val CampTealSoft = Color(0xFFD7F0EE)
/** text on [CampTealSoft] */
val CampTealSoftInk = Color(0xFF0B5C5C)

/** pink for highlights such as "You won" and "Lottery open" */
val CampPink = Color(0xFFF6A9BA)
/** text on [CampPink] */
val CampOnPink = Color(0xFF5A1226)
/** pale pink behind highlight cards */
val CampPinkSoft = Color(0xFFFCE1E7)
/** text on [CampPinkSoft] */
val CampPinkSoftInk = Color(0xFF952042)
/** deep pink for stars and small icons */
val CampPinkDeep = Color(0xFFC83A63)

/** red, only for cancel, reject and remove */
val CampRed = Color(0xFFA4262C)
/** pale red behind "Cancelled" and "Rejected" pills */
val CampRedSoft = Color(0xFFF7E1E1)
/** text on [CampRedSoft] */
val CampRedSoftInk = Color(0xFF8E1F24)

/** grey behind neutral pills such as "Completed" */
val CampNeutral = Color(0xFFEFEAEC)
/** text on [CampNeutral] */
val CampNeutralInk = Color(0xFF4A5256)


/**
 * color blind safe colors for protanopia (red-blind) and deuteranopia (green-blind).
 * Uses blue and orange instead of red and green, which they mix up.
 */
val ColorBlindBlue = Color(0xFF0072B2)
val ColorBlindBlueSoft = Color(0xFFDCEBF6)
val ColorBlindBlueSoftInk = Color(0xFF005A8C)
val ColorBlindSkyBlue = Color(0xFF56B4E9)
val ColorBlindOrange = Color(0xFFE69F00)
val ColorBlindOnOrange = Color(0xFF241800)
val ColorBlindOrangeSoft = Color(0xFFFBEBC8)
val ColorBlindOrangeSoftInk = Color(0xFF7A4E00)
/** darker orange so stars and error text are readable on white */
val ColorBlindAmber = Color(0xFFB86E00)
val ColorBlindVermillion = Color(0xFFB34A00)
val ColorBlindVermillionSoft = Color(0xFFFBE2D2)
val ColorBlindVermillionSoftInk = Color(0xFF8A3A00)

/** tritanopia (blue-blind) colors. They mix up blue/green and yellow/violet but see red well. */
val TritanTeal = Color(0xFF00796B)
val TritanTealSoft = Color(0xFFD2EEEA)
val TritanTealSoftInk = Color(0xFF00584E)
val TritanTealLight = Color(0xFF4DB6AC)
val TritanRed = Color(0xFFC62828)
val TritanRedLight = Color(0xFFEF5350)

