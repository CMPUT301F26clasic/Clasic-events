/**
 * Purpose: A month-by-month calendar of a campsite's availability (Availability Schedule
 * feature). Free nights can be tapped to pick them, nights someone already booked are crossed
 * out with a dashed ring, and days outside the lottery are faded. Used on the Pick dates screen
 * (US 01.04.01).
 * Outstanding issues: Shows every month the lottery covers one under another, so a long
 * lottery means more scrolling.
 */
package com.example.clasicampsite.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.clasicampsite.model.CalendarMonth
import com.example.clasicampsite.ui.theme.CampsiteTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Shows each month the lottery covers as a calendar grid.
 *
 * @param lotteryDates every night in the lottery, as yyyy-MM-dd
 * @param freeDates the nights that can still be picked
 * @param bookedDates the nights someone already reserved
 * @param selectedDates the nights the user has picked
 * @param onToggle called with a free night's date when it is tapped
 * @param modifier extra modifiers such as a testTag
 */
@Composable
fun AvailabilityCalendar(
    lotteryDates: List<String>,
    freeDates: List<String>,
    bookedDates: List<String>,
    selectedDates: List<String>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val inLottery = lotteryDates.toSet()
    val free = freeDates.toSet()
    val booked = bookedDates.toSet()
    val selected = selectedDates.toSet()
    val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CalendarMonth.monthsCovering(lotteryDates + freeDates).forEach { month ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(month.atDay(1).format(monthFormat), style = MaterialTheme.typography.titleMedium)
                Row {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->
                        Text(
                            text = day,
                            style = MaterialTheme.typography.labelMedium,
                            color = CampsiteTheme.colors.muted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                CalendarMonth.grid(month).chunked(7).forEach { week ->
                    Row {
                        week.forEach { day ->
                            Box(
                                modifier = Modifier.weight(1f).height(42.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (day != null) {
                                    val key = day.toString()
                                    DayCell(
                                        day = day,
                                        isFree = key in free,
                                        isBooked = key in booked && key in inLottery,
                                        isSelected = key in selected,
                                        onClick = { onToggle(key) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        CalendarLegend()
    }
}

/**
 * One day in the calendar. Free days are round buttons (teal when picked), booked days are
 * crossed out, and other days are faded numbers.
 *
 * @param day the date shown
 * @param isFree whether the night can be picked
 * @param isBooked whether someone already reserved the night
 * @param isSelected whether the user picked the night
 * @param onClick called when a free day is tapped
 */
@Composable
private fun DayCell(
    day: LocalDate,
    isFree: Boolean,
    isBooked: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    if (isFree) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(38.dp).testTag("date_$day"),
            shape = CircleShape,
            color = if (isSelected) scheme.primary else scheme.primaryContainer,
            contentColor = if (isSelected) scheme.onPrimary else scheme.onPrimaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = day.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                )
            }
        }
    } else if (isBooked) {
        /** booked nights get a dashed ring and a line through, like the design */
        val ring = CampsiteTheme.colors.muted
        Box(
            modifier = Modifier
                .size(38.dp)
                .drawBehind {
                    drawCircle(
                        color = ring,
                        radius = size.minDimension / 2 - 1.dp.toPx(),
                        style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))),
                    )
                }
                .testTag("bookedDate_$day"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = day.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = CampsiteTheme.colors.muted,
                textDecoration = TextDecoration.LineThrough,
            )
        }
    } else {
        Text(
            text = day.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            color = CampsiteTheme.colors.muted.copy(alpha = 0.5f),
        )
    }
}

/** The key under the calendar explaining what each kind of day means. */
@Composable
private fun CalendarLegend() {
    val scheme = MaterialTheme.colorScheme
    val muted = CampsiteTheme.colors.muted
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LegendDot(color = scheme.primary, label = "Picked")
        LegendDot(color = scheme.primaryContainer, label = "Free")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier.size(12.dp).drawBehind {
                    drawCircle(
                        color = muted,
                        radius = size.minDimension / 2 - 0.5.dp.toPx(),
                        style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 3f))),
                    )
                }
            )
            Text("Booked", style = MaterialTheme.typography.bodySmall, color = muted)
        }
        Text("7", style = MaterialTheme.typography.bodySmall, color = muted.copy(alpha = 0.5f))
        Text("Not in lottery", style = MaterialTheme.typography.bodySmall, color = muted)
    }
}

/**
 * A small coloured dot with a word after it, for the calendar key.
 *
 * @param color the dot's colour
 * @param label the word after the dot
 */
@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.bodySmall, color = CampsiteTheme.colors.muted)
    }
}
