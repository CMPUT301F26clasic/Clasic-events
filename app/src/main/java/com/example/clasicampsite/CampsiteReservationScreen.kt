/**
 * Purpose: Shows the entrant's reservations, split into active ones that are still coming up
 * (US 01.06.01) and past ones that are over, cancelled or rejected (US 01.06.02). Tapping an
 * active reservation opens its confirmation, and active reservations can be cancelled (US 01.07.01).
 * After cancelling, the user gets a notification and can download the cancellation as a CSV
 * file (US 01.07.02). Lotteries the user won and hasn't booked yet are listed at the top, with a
 * button to pick dates (US 01.04.01). It follows the Campsite design's "My trips" screen and has
 * the main bottom bar.
 * Outstanding issues: The cancellation notification is sent even if the user turned
 * notifications off, because it is the confirmation they asked for.
 */
package com.example.clasicampsite

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.Lottery
import com.example.clasicampsite.model.Reservation
import com.example.clasicampsite.ui.components.CampsitePhoto
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.MainNavBar
import com.example.clasicampsite.ui.components.MainTab
import com.example.clasicampsite.ui.components.PillTone
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.components.StatusPill
import com.example.clasicampsite.ui.theme.CampsiteTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

/**
 * The My Reservations screen. When it opens it loads this device's reservations and lists them
 * under Active (still coming up, US 01.06.01) and Past (over, cancelled or rejected,
 * US 01.06.02). Tapping an active reservation opens its confirmation. Active reservations have
 * a Cancel button, which asks first because cancelling can't be undone, then updates the list
 * so the reservation moves to Past right away (US 01.07.01). After cancelling, a notification is
 * sent and a button lets the user save the cancellation as a CSV file (US 01.07.02). Lotteries
 * this device won that it hasn't declined or booked yet are shown first, each with a Pick dates
 * button (US 01.04.01).
 *
 * @param navController used to go back and to open other screens
 * @param dbController reads and writes reservations in Firestore
 */
@Composable
fun CampSiteReservationScreen(
    navController: NavController,
    dbController: DatabaseController = remember { DatabaseController() }
) {
    val context = LocalContext.current
    val deviceId = AdminAccess.deviceId(context)
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val coroutineScope = rememberCoroutineScope()

    var wonLotteries by remember { mutableStateOf<List<Lottery>>(emptyList()) }
    var reservations by remember { mutableStateOf<List<Reservation>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var cancelMessage by remember { mutableStateOf("") }
    var reservationToCancel by remember { mutableStateOf<Reservation?>(null) }
    var cancelledReservation by remember { mutableStateOf<Reservation?>(null) }


    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val cancelled = cancelledReservation
        if (uri != null && cancelled != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(cancelled.toCsv().toByteArray())
                }
                Toast.makeText(context, "Cancellation saved as CSV", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Could not save the CSV", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(deviceId) {
        try {
            reservations = dbController.getReservationsForUser(deviceId)
        } catch (e: Exception) {
            errorMessage = "Failed to load reservations: ${e.localizedMessage}"
        } finally {
            isLoading = false
        }
        /** a failed lottery load shouldn't hide the reservations, so it has its own try */
        try {
            wonLotteries = dbController.getWonLotteriesForUser(deviceId)
        } catch (e: Exception) {
            wonLotteries = emptyList()
        }
    }

    val active = Reservation.activeReservations(reservations, today)
    val past = Reservation.pastReservations(reservations, today)

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ScreenHeader(title = "My trips", onBack = { navController.popBackStack() })

            /** lotteries this device won that still need dates picked */
            val winsToBook = wonLotteries.filter {
                it.isWinner(deviceId) && !Reservation.hasActiveReservationFor(reservations, it.id)
            }
            winsToBook.forEach { lottery ->
                Surface(
                    modifier = Modifier.fillMaxWidth().testTag("lotteryWin_${lottery.id}"),
                    shape = MaterialTheme.shapes.medium,
                    color = CampsiteTheme.colors.highlightSoft
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("You won: ${lottery.title}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Pick your nights to book",
                                style = MaterialTheme.typography.bodySmall,
                                color = CampsiteTheme.colors.onHighlightSoft
                            )
                        }
                        Button(
                            onClick = { navController.navigate("available_dates/${lottery.id}") },
                            modifier = Modifier.testTag("pickDatesButton_${lottery.id}")
                        ) {
                            Text("Pick your dates")
                        }
                    }
                }
            }

            if (cancelMessage.isNotBlank()) {
                Text(cancelMessage, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("cancelMessage"))
            }
            val cancelled = cancelledReservation
            if (cancelled != null) {
                OutlinedButton(
                    onClick = { csvLauncher.launch("cancellation-${cancelled.id}.csv") },
                    modifier = Modifier.fillMaxWidth().testTag("downloadCancelCsvButton")
                ) {
                    Text("Download cancellation as CSV")
                }
            }

            if (isLoading) {
                CircularProgressIndicator()
            } else if (errorMessage != null) {
                Text(errorMessage ?: "", color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("errorText"))
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).testTag("reservationsList"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            "Active · ${active.size}",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(top = 4.dp).testTag("activeHeader")
                        )
                    }
                    if (active.isEmpty()) {
                        item {
                            Text(
                                "No active reservations.",
                                color = CampsiteTheme.colors.muted,
                                modifier = Modifier.testTag("noActiveText")
                            )
                        }
                    }
                    items(active) { reservation ->
                        ReservationCard(
                            reservation,
                            today = today,
                            onClick = { navController.navigate("reservation_confirmation/${reservation.id}") },
                            onCancel = if (reservation.canCancel(today)) {
                                { reservationToCancel = reservation }
                            } else {
                                null
                            },
                        )
                    }

                    item {
                        Text(
                            "Past · ${past.size}",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(top = 12.dp).testTag("pastHeader")
                        )
                    }
                    if (past.isEmpty()) {
                        item {
                            Text(
                                "No past reservations.",
                                color = CampsiteTheme.colors.muted,
                                modifier = Modifier.testTag("noPastText")
                            )
                        }
                    }
                    items(past) { reservation ->
                        ReservationCard(reservation, today = today, onClick = null, onCancel = null)
                    }
                    item { Spacer(modifier = Modifier.height(8.dp)) }
                }
            }
        }

        MainNavBar(navController = navController, selected = MainTab.Trips)
    }

    val toCancel = reservationToCancel
    if (toCancel != null) {
        AlertDialog(
            onDismissRequest = { reservationToCancel = null },
            title = { Text("Cancel this reservation?") },
            text = { Text("Your nights at ${toCancel.campsiteName} will be given up. This can't be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        reservationToCancel = null
                        coroutineScope.launch {
                            try {
                                dbController.cancelReservation(toCancel.id)
                                val nowCancelled = toCancel.copy(status = "cancelled")
                                reservations = reservations.map {
                                    if (it.id == toCancel.id) nowCancelled else it
                                }
                                cancelledReservation = nowCancelled
                                cancelMessage = try {
                                    dbController.sendNotification(deviceId, nowCancelled.cancellationMessage())
                                    nowCancelled.cancellationMessage() + " A confirmation was sent to your notifications."
                                } catch (e: Exception) {
                                    nowCancelled.cancellationMessage() + " The notification could not be sent."
                                }
                            } catch (e: Exception) {
                                cancelMessage = "Failed to cancel: ${e.localizedMessage}"
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirmCancelButton")
                ) {
                    Text("Cancel reservation")
                }
            },
            dismissButton = {
                TextButton(onClick = { reservationToCancel = null }) {
                    Text("Keep it")
                }
            }
        )
    }
}

/**
 * One reservation in the list, as a white card with a photo square, the campsite, dates and
 * nights, and a status pill. Active ones can be tapped and cancelled.
 *
 * @param reservation the reservation to show
 * @param today today's date as yyyy-MM-dd, to tell active stays from finished ones
 * @param onClick called when the card is tapped, or null so past reservations can't be tapped
 * @param onCancel called when Cancel is tapped, or null to hide the Cancel button
 */
@Composable
private fun ReservationCard(
    reservation: Reservation,
    today: String,
    onClick: (() -> Unit)?,
    onCancel: (() -> Unit)?
) {
    val (statusText, tone) = when {
        reservation.status == "cancelled" -> "Cancelled" to PillTone.Danger
        reservation.status == "rejected" -> "Rejected" to PillTone.Danger
        reservation.isUpcoming(today) -> "Active" to PillTone.Primary
        else -> "Completed" to PillTone.Neutral
    }
    InfoCard(
        modifier = Modifier.testTag("reservation_${reservation.id}"),
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CampsitePhoto(
                image = "",
                modifier = Modifier.size(56.dp).clip(MaterialTheme.shapes.small)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    reservation.campsiteName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${dateRange(reservation.dates)} · ${reservation.nights()} night(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = CampsiteTheme.colors.muted
                )
            }
            StatusPill(text = statusText, tone = tone)
        }
        if (onCancel != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onClick != null) {
                    Button(onClick = onClick) {
                        Text("Details")
                    }
                }
                TextButton(
                    onClick = onCancel,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("cancelButton_${reservation.id}")
                ) {
                    Text("Cancel")
                }
            }
        }
    }
}

/**
 * Turns a reservation's dates into a short range like "Jul 17 – Jul 19, 2027".
 *
 * @param dates the booked nights as yyyy-MM-dd
 * @return the first and last night, or the dates as they are if they can't be read
 */
private fun dateRange(dates: List<String>): String {
    val sorted = dates.sorted()
    if (sorted.isEmpty()) return "No dates"
    return try {
        val first = LocalDate.parse(sorted.first())
        val last = LocalDate.parse(sorted.last())
        val dayFormat = DateTimeFormatter.ofPattern("MMM d", Locale.US)
        if (first == last) {
            first.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US))
        } else {
            "${first.format(dayFormat)} – ${last.format(dayFormat)}, ${last.year}"
        }
    } catch (e: Exception) {
        sorted.joinToString(", ")
    }
}
