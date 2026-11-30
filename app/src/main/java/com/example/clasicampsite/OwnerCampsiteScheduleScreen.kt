/**
 * Purpose: Lets a campsite owner view currently booked dates (#25) and filter
 * past, active, and cancelled reservations (#26) for one of their campsites, and reject an
 * upcoming reservation (US 02.08.01). Rejecting frees the dates and notifies the camper,
 * unless they turned notifications off. Styled like the Campsite design's owner bookings screen:
 * a month calendar of booked nights, filter chips, a card per guest with their initials, Message
 * (US 02.12.01) and Reject buttons, and a bottom sheet asking for the reason before rejecting.
 * Outstanding issues: Rejected reservations are listed under the Cancelled filter.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-27: "Let an owner reject a reservation with a reason" (AI_Usage.md
 *   Claude #19)
 * - Gemini (Google), 2026-11-30: "I want to add notifications when campsite is won or lost (#5),
 *   owner booked dates (#25), and owner past/active/cancelled reservations (#26)" (AI_Usage.md
 *   Gemini)
 */
package com.example.clasicampsite

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.CalendarMonth
import com.example.clasicampsite.model.Reservation
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.InitialsAvatar
import com.example.clasicampsite.ui.components.PillChip
import com.example.clasicampsite.ui.components.PillTone
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.components.StatusPill
import com.example.clasicampsite.ui.theme.CampsiteTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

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
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerCampsiteScheduleScreen(
    navController: NavController,
    campsiteId: String,
    dbController: DatabaseController = remember { DatabaseController() },
) {
    /** Dispatchers.Main keeps screen updates on the main thread; in tests they could otherwise run on Firestore's thread and crash */
    val scope = rememberCoroutineScope { Dispatchers.Main }
    val context = LocalContext.current
    val ownerId = remember { AdminAccess.deviceId(context) }

    var campsiteName by remember { mutableStateOf("") }
    var reservations by remember { mutableStateOf<List<Reservation>>(emptyList()) }
    var bookedDates by remember { mutableStateOf<List<String>>(emptyList()) }
    /** each guest's name, by device ID, so cards show names instead of IDs */
    var guestNames by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var selectedFilter by remember { mutableStateOf(ReservationFilter.ALL) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var reservationToReject by remember { mutableStateOf<Reservation?>(null) }
    var rejectReason by remember { mutableStateOf("") }
    var rejectMessage by remember { mutableStateOf<String?>(null) }
    /** the guest the owner is writing to (US 02.12.01) */
    var messageGuest by remember { mutableStateOf<Reservation?>(null) }
    var sendingMessage by remember { mutableStateOf(false) }
    var messageError by remember { mutableStateOf<String?>(null) }

    val todayStr = remember { LocalDate.now().toString() }

    LaunchedEffect(campsiteId) {
        /** run on the main thread: in tests this could otherwise carry on on Firestore's thread and crash the screen */
        withContext(Dispatchers.Main) {
            try {
                isLoading = true
                errorMessage = null

                val campsite = dbController.getCampsite(campsiteId)
                campsiteName = campsite?.name ?: "Campsite"

                val loaded = dbController.getReservationsForCampsite(campsiteId)
                reservations = loaded
                bookedDates = upcomingBookedDates(loaded, todayStr)
                /** names are extras, so a guest that fails to load just shows as "Guest" */
                guestNames = loaded.map { it.userId }.distinct().associateWith { id ->
                    runCatching { dbController.getUser(id).name }.getOrNull().orEmpty()
                }
            } catch (e: Exception) {
                errorMessage = "Failed to load schedule: ${e.localizedMessage}"
            } finally {
                isLoading = false
            }
        }
    }

    val statusOf: (Reservation) -> String = { res ->
        val isPast = !res.isCancelledOrRejected() && res.dates.maxOrNull()?.let { it < todayStr } == true
        when {
            res.status.equals("rejected", ignoreCase = true) -> "Rejected"
            res.status.equals("cancelled", ignoreCase = true) -> "Cancelled"
            isPast -> "Past"
            else -> "Active"
        }
    }
    val filteredReservations = remember(reservations, selectedFilter, todayStr) {
        reservations.filter { res ->
            val status = statusOf(res)
            when (selectedFilter) {
                ReservationFilter.ALL -> true
                ReservationFilter.CANCELLED -> status == "Cancelled" || status == "Rejected"
                ReservationFilter.PAST -> status == "Past"
                ReservationFilter.ACTIVE -> status == "Active"
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(
            title = "Bookings",
            titleTag = "ownerScheduleTitle",
            subtitle = campsiteName.ifBlank { null },
            onBack = { navController.popBackStack() },
        )

        when {
            isLoading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Text("Loading bookings...", color = CampsiteTheme.colors.muted)
            }

            errorMessage != null -> InfoCard {
                Text(errorMessage ?: "", color = MaterialTheme.colorScheme.error)
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).testTag("ownerReservationsList"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                /** booked nights from today on, as month calendars (#25) */
                item {
                    InfoCard {
                        Text("Booked nights", style = MaterialTheme.typography.titleSmall)
                        if (bookedDates.isEmpty()) {
                            Text(
                                text = "No upcoming booked dates.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CampsiteTheme.colors.muted,
                                modifier = Modifier.testTag("noBookedDatesText"),
                            )
                        } else {
                            BookedCalendar(bookedDates = bookedDates, modifier = Modifier.testTag("bookedDatesList"))
                        }
                    }
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ReservationFilter.entries.toList()) { filter ->
                            val count = reservations.count { res ->
                                val status = statusOf(res)
                                when (filter) {
                                    ReservationFilter.ALL -> true
                                    ReservationFilter.CANCELLED -> status == "Cancelled" || status == "Rejected"
                                    ReservationFilter.PAST -> status == "Past"
                                    ReservationFilter.ACTIVE -> status == "Active"
                                }
                            }
                            PillChip(
                                label = "${filter.label} · $count",
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
                            )
                        }
                    }
                }

                rejectMessage?.let { message ->
                    item {
                        Text(message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("rejectMessage"))
                    }
                }

                if (filteredReservations.isEmpty()) {
                    item {
                        Text(
                            text = "No ${selectedFilter.label.lowercase()} reservations.",
                            color = CampsiteTheme.colors.muted,
                            modifier = Modifier.testTag("emptyReservationsText"),
                        )
                    }
                }
                items(filteredReservations, key = { it.id.ifBlank { it.hashCode().toString() } }) { res ->
                    GuestCard(
                        reservation = res,
                        guestName = guestNames[res.userId].orEmpty(),
                        status = statusOf(res),
                        canReject = res.canReject(todayStr),
                        onMessage = { messageGuest = res; messageError = null },
                        onReject = {
                            reservationToReject = res
                            rejectReason = ""
                        },
                    )
                }
                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }
    }

    messageGuest?.let { res ->
        MessageReserverDialog(
            recipientName = guestNames[res.userId].orEmpty().ifBlank { "this guest" },
            isSending = sendingMessage,
            error = messageError,
            onDismiss = { messageGuest = null },
            onSend = { text ->
                scope.launch {
                    sendingMessage = true
                    messageError = null
                    try {
                        dbController.sendMessageToReserver(ownerId, campsiteId, res.userId, text)
                        messageGuest = null
                        rejectMessage = "Message sent."
                    } catch (e: Exception) {
                        messageError = e.localizedMessage
                    } finally {
                        sendingMessage = false
                    }
                }
            },
        )
    }

    /** the design's bottom sheet: the reason is sent to the camper with the rejection */
    reservationToReject?.let { res ->
        val name = guestNames[res.userId].orEmpty().ifBlank { "this guest" }
        ModalBottomSheet(
            onDismissRequest = { reservationToReject = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Reject $name's booking?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "${shortRange(res.dates)} at ${campsiteName.ifBlank { "this campsite" }}. The nights open up again, and the camper gets a notification with your reason.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CampsiteTheme.colors.muted,
                )
                OutlinedTextField(
                    value = rejectReason,
                    onValueChange = { rejectReason = it },
                    label = { Text("Reason (sent to the camper)") },
                    minLines = 3,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().testTag("rejectReasonField"),
                )
                Button(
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirmRejectButton"),
                ) {
                    Text("Reject reservation")
                }
                TextButton(onClick = { reservationToReject = null }, modifier = Modifier.fillMaxWidth()) {
                    Text("Keep it")
                }
            }
        }
    }
}

/**
 * One guest's booking: their initials, name, nights and status, with Message and Reject buttons.
 *
 * @param reservation the booking
 * @param guestName the guest's name, or "" if unknown
 * @param status "Active", "Past", "Cancelled" or "Rejected"
 * @param canReject whether the booking can still be rejected
 * @param onMessage called when Message is tapped
 * @param onReject called when Reject is tapped
 */
@Composable
private fun GuestCard(
    reservation: Reservation,
    guestName: String,
    status: String,
    canReject: Boolean,
    onMessage: () -> Unit,
    onReject: () -> Unit,
) {
    val tone = when (status) {
        "Rejected", "Cancelled" -> PillTone.Danger
        "Past" -> PillTone.Neutral
        else -> PillTone.Primary
    }
    InfoCard(modifier = Modifier.testTag("ownerReservationItem")) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            InitialsAvatar(name = guestName, tone = if (status == "Active") PillTone.Primary else PillTone.Highlight, size = 42.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    guestName.ifBlank { "Guest ${reservation.userId.take(6)}" },
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    "${shortRange(reservation.dates)} · ${reservation.nights()} night(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = CampsiteTheme.colors.muted,
                )
            }
            StatusPill(text = "Status: $status", tone = tone)
        }
        if (status == "Active") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onMessage, modifier = Modifier.weight(1f).height(42.dp).testTag("messageGuestButton_${reservation.id}")) {
                    Text("Message")
                }
                if (canReject) {
                    OutlinedButton(
                        onClick = onReject,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f).height(42.dp).testTag("rejectButton_${reservation.id}"),
                    ) {
                        Text("Reject", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/**
 * Month calendars with the booked nights filled in, like the design's "Booked nights" card.
 *
 * @param bookedDates the booked nights as yyyy-MM-dd
 * @param modifier extra modifiers such as a testTag
 */

/**
 * The following function is from Google, Gemini,
 * "Add ability for campsite owner to view currently booked dates (#25)", 2026-11-29
 */

@Composable
private fun BookedCalendar(bookedDates: List<String>, modifier: Modifier = Modifier) {
    val booked = bookedDates.toSet()
    val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CalendarMonth.monthsCovering(bookedDates).forEach { month ->
            Text(month.atDay(1).format(monthFormat), style = MaterialTheme.typography.labelLarge, color = CampsiteTheme.colors.muted)
            CalendarMonth.grid(month).chunked(7).forEach { week ->
                Row {
                    week.forEach { day ->
                        Box(modifier = Modifier.weight(1f).height(36.dp), contentAlignment = Alignment.Center) {
                            if (day != null) {
                                val isBooked = day.toString() in booked
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (isBooked) MaterialTheme.colorScheme.primary else Color.Transparent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        day.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isBooked) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isBooked) MaterialTheme.colorScheme.onPrimary else CampsiteTheme.colors.muted.copy(alpha = 0.6f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Turns booked nights into a short range like "Dec 4 – 5".
 *
 * @param dates the nights as yyyy-MM-dd
 * @return the first and last night, or "No dates"
 */
private fun shortRange(dates: List<String>): String {
    val sorted = dates.sorted()
    if (sorted.isEmpty()) return "No dates"
    return try {
        val format = DateTimeFormatter.ofPattern("MMM d", Locale.US)
        val first = LocalDate.parse(sorted.first())
        val last = LocalDate.parse(sorted.last())
        if (first == last) first.format(format) else "${first.format(format)} – ${last.format(format)}"
    } catch (e: Exception) {
        sorted.joinToString(", ")
    }
}
