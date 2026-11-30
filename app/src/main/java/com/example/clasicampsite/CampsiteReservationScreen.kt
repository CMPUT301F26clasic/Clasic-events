/**
 * Purpose: Shows the entrant's reservations, split into active ones that are still coming up
 * (US 01.06.01) and past ones that are over, cancelled or rejected (US 01.06.02). Tapping an
 * active reservation opens its confirmation, and active reservations can be cancelled (US 01.07.01).
 * After cancelling, the user gets a notification and can download the cancellation as a CSV
 * file (US 01.07.02). Lotteries the user won and hasn't booked yet are listed at the top, with a
 * button to pick dates (US 01.04.01). It follows the Campsite design's "My trips" screen: Active
 * and Past chips, big photo cards with Details, CSV and Cancel buttons for coming-up trips, and
 * small rows with a status pill for trips that have ended, plus the main bottom bar.
 * Outstanding issues: The cancellation notification is sent even if the user turned
 * notifications off, because it is the confirmation they asked for.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-24: "Show a user their active and past reservations" (AI_Usage.md
 *   Claude #12)
 * - Claude (Anthropic), 2026-11-24: "Let a user cancel a reservation" (AI_Usage.md Claude #13)
 * - Claude (Anthropic), 2026-11-24: "Confirm a cancellation by notification and CSV" (AI_Usage.md
 *   Claude #14)
 * - Claude (Anthropic), 2026-11-29: Cartoon campsite pictures (AI_Usage.md Claude #29)
 * - Claude (Anthropic), 2026-11-30: Manage Lottery redesign (AI_Usage.md Claude #34)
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
import com.example.clasicampsite.ui.components.StatusPill
import com.example.clasicampsite.ui.theme.CampsiteTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.text.font.FontWeight
import com.example.clasicampsite.model.Campsite
import com.example.clasicampsite.ui.components.CapsLabel
import com.example.clasicampsite.ui.components.PillChip
import java.time.temporal.ChronoUnit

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
    /** each reservation's campsite, for the trip photos */
    var campsitesById by remember { mutableStateOf<Map<String, Campsite>>(emptyMap()) }
    /** the trip the CSV button was tapped on (US 01.05.02) */
    var csvReservation by remember { mutableStateOf<Reservation?>(null) }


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

    val tripCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val trip = csvReservation
        if (uri != null && trip != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(trip.toCsv().toByteArray())
                }
                Toast.makeText(context, "Reservation saved as CSV", Toast.LENGTH_SHORT).show()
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
        /** photos are extras, so a campsite that fails to load just shows the placeholder */
        campsitesById = reservations.map { it.campsiteId }.distinct().mapNotNull { id ->
            runCatching { dbController.getCampsite(id) }.getOrNull()?.let { id to it }
        }.toMap()
        /** a failed lottery load shouldn't hide the reservations, so it has its own try */
        try {
            wonLotteries = dbController.getWonLotteriesForUser(deviceId)
        } catch (e: Exception) {
            wonLotteries = emptyList()
        }
    }

    val active = Reservation.activeReservations(reservations, today)
    val past = Reservation.pastReservations(reservations, today)
    val listState = rememberLazyListState()
    /** list position of the "Recently ended" heading, so the Past chip can jump to it */
    val pastIndex = active.size + (if (active.isEmpty()) 2 else 1)
    val showingPast = listState.firstVisibleItemIndex >= pastIndex

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "My trips",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp).testTag("myTripsTitle")
            )

            /** Active and Past chips; tapping one scrolls the list to that part */
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip(
                    label = "Active · ${active.size}",
                    selected = !showingPast,
                    onClick = { coroutineScope.launch { listState.animateScrollToItem(0) } },
                    modifier = Modifier.testTag("activeChip")
                )
                PillChip(
                    label = "Past · ${past.size}",
                    selected = showingPast,
                    onClick = { coroutineScope.launch { listState.animateScrollToItem(pastIndex) } },
                    modifier = Modifier.testTag("pastChip")
                )
            }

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
                            Text("Pick dates")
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
                    Text("Download cancellation CSV")
                }
            }

            if (isLoading) {
                CircularProgressIndicator()
            } else if (errorMessage != null) {
                Text(errorMessage ?: "", color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("errorText"))
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).testTag("reservationsList"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { CapsLabel("Coming up", modifier = Modifier.testTag("activeHeader")) }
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
                        ActiveTripCard(
                            reservation = reservation,
                            campsite = campsitesById[reservation.campsiteId],
                            today = today,
                            onDetails = { navController.navigate("reservation_confirmation/${reservation.id}") },
                            onCsv = {
                                csvReservation = reservation
                                tripCsvLauncher.launch("reservation-${reservation.id}.csv")
                            },
                            onCancel = if (reservation.canCancel(today)) {
                                { reservationToCancel = reservation }
                            } else {
                                null
                            },
                        )
                    }

                    item {
                        CapsLabel("Recently ended", modifier = Modifier.padding(top = 8.dp).testTag("pastHeader"))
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
                        PastTripRow(reservation = reservation, today = today)
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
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
 * A coming-up trip as a big card from the design: the campsite photo with an "Active · in N days"
 * pill, the campsite, dates and nights, and Details, CSV and Cancel buttons. Tapping the card
 * opens its confirmation.
 *
 * @param reservation the reservation to show
 * @param campsite its campsite, for the photo, or null if it couldn't be loaded
 * @param today today's date as yyyy-MM-dd
 * @param onDetails opens the reservation's confirmation
 * @param onCsv saves the reservation as a CSV file (US 01.05.02)
 * @param onCancel called when Cancel is tapped, or null to hide the Cancel button
 */
@Composable
private fun ActiveTripCard(
    reservation: Reservation,
    campsite: Campsite?,
    today: String,
    onDetails: () -> Unit,
    onCsv: () -> Unit,
    onCancel: (() -> Unit)?
) {
    Card(
        onClick = onDetails,
        modifier = Modifier.fillMaxWidth().testTag("reservation_${reservation.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, CampsiteTheme.colors.line)
    ) {
        Box {
            CampsitePhoto(
                image = campsite?.image ?: "",
                sceneKey = reservation.campsiteId,
                contentDescription = "Photo of ${reservation.campsiteName}",
                modifier = Modifier.fillMaxWidth().height(110.dp)
            )
            StatusPill(
                text = activeLabel(reservation, today),
                tone = PillTone.Primary,
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
            )
        }
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                reservation.campsiteName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${dateRange(reservation.dates)} · ${reservation.nights()} night(s)",
                style = MaterialTheme.typography.bodySmall,
                color = CampsiteTheme.colors.muted
            )
        }
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = onDetails, modifier = Modifier.weight(1f).height(42.dp)) {
                Text("Details")
            }
            OutlinedButton(onClick = onCsv, modifier = Modifier.weight(1f).height(42.dp).testTag("tripCsvButton_${reservation.id}")) {
                Text("CSV")
            }
            if (onCancel != null) {
                OutlinedButton(
                    onClick = onCancel,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f).height(42.dp).testTag("cancelButton_${reservation.id}")
                ) {
                    Text("Cancel")
                }
            }
        }
    }
}

/**
 * A finished, cancelled or rejected trip as a small row with a status pill.
 *
 * @param reservation the reservation to show
 * @param today today's date as yyyy-MM-dd
 */
@Composable
private fun PastTripRow(reservation: Reservation, today: String) {
    val (statusText, tone) = when {
        reservation.status == "cancelled" -> "✕ Cancelled" to PillTone.Danger
        reservation.status == "rejected" -> "✕ Rejected" to PillTone.Danger
        reservation.isUpcoming(today) -> "Active" to PillTone.Primary
        else -> "✓ Completed" to PillTone.Neutral
    }
    InfoCard(modifier = Modifier.testTag("reservation_${reservation.id}")) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    reservation.campsiteName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    dateRange(reservation.dates),
                    style = MaterialTheme.typography.bodySmall,
                    color = CampsiteTheme.colors.muted
                )
            }
            StatusPill(text = statusText, tone = tone)
        }
    }
}

/**
 * The pill on an active trip's photo, like "Active · in 8 days" or "Active · now".
 *
 * @param reservation the reservation
 * @param today today's date as yyyy-MM-dd
 * @return the pill's words
 */
private fun activeLabel(reservation: Reservation, today: String): String {
    val first = reservation.dates.minOrNull() ?: return "Active"
    return try {
        val days = ChronoUnit.DAYS.between(LocalDate.parse(today), LocalDate.parse(first))
        when {
            days <= 0 -> "Active · now"
            days == 1L -> "Active · tomorrow"
            else -> "Active · in $days days"
        }
    } catch (e: Exception) {
        "Active"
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
