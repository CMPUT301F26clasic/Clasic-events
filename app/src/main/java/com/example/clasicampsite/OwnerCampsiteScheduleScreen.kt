/**
 * Purpose: Lets a campsite owner view currently booked dates (#25) and filter
 * past, active, and cancelled reservations (#26) for one of their campsites, and reject an
 * upcoming reservation (US 02.08.01). Rejecting frees the dates and notifies the camper,
 * unless they turned notifications off. Styled like the Campsite design's owner bookings screen.
 * Outstanding issues: Rejected reservations are listed under the Cancelled filter.
 */
package com.example.clasicampsite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.Reservation
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.PillTone
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.components.StatusPill
import com.example.clasicampsite.ui.theme.CampsiteTheme
import kotlinx.coroutines.launch
import java.time.LocalDate

/** The filter chips shown above the reservation list (#26). */
private enum class ReservationFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    PAST("Past"),
    CANCELLED("Cancelled"),
}

/**
 * Returns the booked nights from [today] on, with no repeats, in order (#25).
 *
 * @param reservations every reservation for the campsite
 * @param today today's date, like "2027-05-07"
 * @return the nights taken by active reservations
 */
private fun upcomingBookedDates(reservations: List<Reservation>, today: String): List<String> =
    Reservation.bookedDates(reservations).filter { it >= today }.distinct().sorted()

/**
 * Shows booked dates and reservation history for [campsiteId], and lets the owner reject an
 * upcoming reservation (US 02.08.01).
 *
 * @param navController used to go back to My Campsites
 * @param campsiteId the Firestore ID of the campsite whose bookings are shown
 * @param dbController where the campsite and reservations are loaded from and saved
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnerCampsiteScheduleScreen(
    navController: NavController,
    campsiteId: String,
    dbController: DatabaseController = remember { DatabaseController() },
) {
    val scope = rememberCoroutineScope()

    var campsiteName by remember { mutableStateOf("") }
    var reservations by remember { mutableStateOf<List<Reservation>>(emptyList()) }
    var bookedDates by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedFilter by remember { mutableStateOf(ReservationFilter.ALL) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var reservationToReject by remember { mutableStateOf<Reservation?>(null) }
    var rejectReason by remember { mutableStateOf("") }
    var rejectMessage by remember { mutableStateOf<String?>(null) }

    val todayStr = remember { LocalDate.now().toString() }

    LaunchedEffect(campsiteId) {
        try {
            isLoading = true
            errorMessage = null

            val campsite = dbController.getCampsite(campsiteId)
            campsiteName = campsite?.name ?: "Campsite"

            val loaded = dbController.getReservationsForCampsite(campsiteId)
            reservations = loaded
            bookedDates = upcomingBookedDates(loaded, todayStr)
        } catch (e: Exception) {
            errorMessage = "Failed to load schedule: ${e.localizedMessage}"
        } finally {
            isLoading = false
        }
    }

    val filteredReservations = remember(reservations, selectedFilter, todayStr) {
        reservations.filter { res ->
            when (selectedFilter) {
                ReservationFilter.ALL -> true
                ReservationFilter.CANCELLED -> res.isCancelledOrRejected()
                ReservationFilter.PAST -> !res.isCancelledOrRejected() &&
                        res.dates.maxOrNull()?.let { it < todayStr } == true
                ReservationFilter.ACTIVE -> !res.isCancelledOrRejected() &&
                        res.dates.maxOrNull()?.let { it >= todayStr } != false
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ScreenHeader(
            title = "Bookings & Reservations",
            titleTag = "ownerScheduleTitle",
            subtitle = campsiteName.ifBlank { null },
            onBack = { navController.popBackStack() },
        )

        when {
            isLoading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                    Text("Loading bookings...", color = CampsiteTheme.colors.muted)
                }
            }

            errorMessage != null -> {
                Text(errorMessage ?: "", color = MaterialTheme.colorScheme.error)
            }

            else -> {
                /** booked nights from today on (#25) */
                InfoCard {
                    Text(text = "Currently Booked Dates", style = MaterialTheme.typography.titleMedium)
                    if (bookedDates.isEmpty()) {
                        Text(
                            text = "No upcoming booked dates.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CampsiteTheme.colors.muted,
                            modifier = Modifier.testTag("noBookedDatesText"),
                        )
                    } else {
                        FlowRow(
                            modifier = Modifier.testTag("bookedDatesList"),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            bookedDates.forEach { date -> StatusPill(text = date, tone = PillTone.Primary) }
                        }
                    }
                }

                Text(text = "Reservations", style = MaterialTheme.typography.titleLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ReservationFilter.entries.toList()) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
                        )
                    }
                }

                rejectMessage?.let { message ->
                    Text(message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("rejectMessage"))
                }

                if (filteredReservations.isEmpty()) {
                    Text(
                        text = "No ${selectedFilter.label.lowercase()} reservations.",
                        color = CampsiteTheme.colors.muted,
                        modifier = Modifier.testTag("emptyReservationsText"),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f).testTag("ownerReservationsList"),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(filteredReservations, key = { it.id.ifBlank { it.hashCode().toString() } }) { res ->
                            val isPast = !res.isCancelledOrRejected() &&
                                    res.dates.maxOrNull()?.let { it < todayStr } == true
                            val displayStatus = when {
                                res.status.equals("rejected", ignoreCase = true) -> "Rejected"
                                res.status.equals("cancelled", ignoreCase = true) -> "Cancelled"
                                isPast -> "Past"
                                else -> "Active"
                            }
                            val tone = when (displayStatus) {
                                "Rejected", "Cancelled" -> PillTone.Danger
                                "Past" -> PillTone.Neutral
                                else -> PillTone.Primary
                            }

                            InfoCard(modifier = Modifier.testTag("ownerReservationItem")) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "Status: $displayStatus",
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f),
                                    )
                                    StatusPill(text = "${res.nights()} night(s)", tone = tone)
                                }
                                Text(
                                    text = if (res.dates.isEmpty()) "No dates" else res.dates.sorted().joinToString(", "),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = "Guest ID: ${res.userId}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CampsiteTheme.colors.muted,
                                )
                                if (res.canReject(todayStr)) {
                                    TextButton(
                                        onClick = {
                                            reservationToReject = res
                                            rejectReason = ""
                                        },
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error,
                                        ),
                                        modifier = Modifier.testTag("rejectButton_${res.id}"),
                                    ) {
                                        Text("Reject")
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(8.dp)) }
                    }
                }
            }
        }
    }

    reservationToReject?.let { res ->
        AlertDialog(
            onDismissRequest = { reservationToReject = null },
            title = { Text("Reject this reservation?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${res.dates.sorted().joinToString(", ")}. The nights open up again and the camper is notified.")
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it },
                        label = { Text("Reason (optional)") },
                        modifier = Modifier.fillMaxWidth().testTag("rejectReasonField"),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val reason = rejectReason
                        reservationToReject = null
                        scope.launch {
                            try {
                                dbController.rejectReservation(res.id)
                                val nowRejected = res.copy(status = "rejected")
                                reservations = reservations.map { if (it.id == res.id) nowRejected else it }
                                bookedDates = upcomingBookedDates(reservations, todayStr)
                                rejectMessage = try {
                                    /** campers who turned notifications off aren't sent one (US 01.10.01) */
                                    if (dbController.wantsNotifications(res.userId)) {
                                        dbController.sendNotification(res.userId, nowRejected.rejectionMessage(reason))
                                        "Reservation rejected. The camper was notified."
                                    } else {
                                        "Reservation rejected. The camper has notifications turned off."
                                    }
                                } catch (e: Exception) {
                                    "Reservation rejected, but the notification could not be sent."
                                }
                            } catch (e: Exception) {
                                rejectMessage = "Could not reject the reservation: ${e.localizedMessage}"
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirmRejectButton"),
                ) {
                    Text("Reject reservation", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { reservationToReject = null }) {
                    Text("Keep it")
                }
            },
        )
    }
}
