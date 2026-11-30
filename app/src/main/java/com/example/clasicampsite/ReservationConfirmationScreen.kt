/**
 * Purpose: Shows the confirmation of a reservation (US 01.05.01) and lets the entrant download it
 * as a CSV file (US 01.05.02). The card shows the campsite's photo, place, the booked nights and
 * the total price, in the same style as the rest of the app.
 * Outstanding issues: None.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-29: Cartoon campsite pictures (AI_Usage.md Claude #29)
 * - Claude (Anthropic), 2026-11-30: Manage Lottery redesign (AI_Usage.md Claude #34)
 */
package com.example.clasicampsite

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.Campsite
import com.example.clasicampsite.model.Reservation
import com.example.clasicampsite.ui.components.BottomActionBar
import com.example.clasicampsite.ui.components.CampsitePhoto
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.PillTone
import com.example.clasicampsite.ui.components.PriceText
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.components.StatusPill
import com.example.clasicampsite.ui.theme.CampsiteTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Confirms a new reservation and lets the user download it as a CSV (US 01.05.01).
 *
 * @param navController used to leave the screen
 * @param reservationId the Firestore ID of the reservation to confirm
 * @param dbController where the reservation is loaded from
 */
@Composable
fun ReservationConfirmationScreen(
    navController: NavController,
    reservationId: String,
    dbController: DatabaseController = remember { DatabaseController() }
) {
    val context = LocalContext.current

    var reservation by remember { mutableStateOf<Reservation?>(null) }
    var campsite by remember { mutableStateOf<Campsite?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    /** US 01.05.02: lets the user pick where to save the CSV file */
    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val currentReservation = reservation
        if (uri != null && currentReservation != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(currentReservation.toCsv().toByteArray())
                }
                Toast.makeText(context, "Reservation saved as CSV", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Could not save the CSV", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(reservationId) {
        try {
            val loaded = dbController.getReservation(reservationId)
            reservation = loaded
            if (loaded == null) {
                errorMessage = "Reservation not found."
            } else {
                /** the photo, place and price are extras, so the confirmation still shows without them */
                campsite = runCatching { dbController.getCampsite(loaded.campsiteId) }.getOrNull()
            }
        } catch (e: Exception) {
            errorMessage = "Failed to load reservation: ${e.localizedMessage}"
        } finally {
            isLoading = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val currentReservation = reservation
            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (errorMessage != null) {
                ScreenHeader(title = "Reservation", onBack = { navController.popBackStack() })
                InfoCard {
                    Text(errorMessage ?: "", color = MaterialTheme.colorScheme.error)
                }
            } else if (currentReservation != null) {
                ConfirmedHero()
                ReservationCard(reservation = currentReservation, campsite = campsite)
                InfoCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_bell),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            "A confirmation was also sent to your notifications.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        BottomActionBar {
            val currentReservation = reservation
            if (currentReservation != null && errorMessage == null) {
                OutlinedButton(
                    onClick = { csvLauncher.launch("reservation-${currentReservation.id}.csv") },
                    modifier = Modifier.weight(1f).height(52.dp).testTag("downloadCsvButton")
                ) {
                    Text("Download CSV")
                }
            }
            Button(
                onClick = { navController.popBackStack("home", inclusive = false) },
                modifier = Modifier.weight(1f).height(52.dp).testTag("doneButton")
            ) {
                Text("Done")
            }
        }
    }
}

/** The big ticket icon and "Reservation Confirmed" title at the top of the screen. */
@Composable
private fun ConfirmedHero() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_ticket),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(34.dp)
            )
        }
        Text(
            "Reservation Confirmed",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.testTag("confirmedTitle")
        )
        Text(
            "Your spot is booked. Enjoy your trip!",
            style = MaterialTheme.typography.bodyMedium,
            color = CampsiteTheme.colors.muted,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * The booking details: campsite photo, name and place, the booked nights as pills, and the total.
 *
 * @param reservation the reservation being confirmed
 * @param campsite the campsite it is for, or null if it could not be loaded
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReservationCard(reservation: Reservation, campsite: Campsite?) {
    InfoCard {
        if (campsite != null) {
            CampsitePhoto(
                image = campsite.image,
                sceneKey = campsite.id,
                contentDescription = "Photo of ${reservation.campsiteName}",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(MaterialTheme.shapes.medium)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    reservation.campsiteName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val location = campsite?.location.orEmpty()
                if (location.isNotBlank()) {
                    Text(location, style = MaterialTheme.typography.bodySmall, color = CampsiteTheme.colors.muted)
                }
            }
            val (label, tone) = statusLabel(reservation.status)
            StatusPill(text = label, tone = tone)
        }

        HorizontalDivider(color = CampsiteTheme.colors.line)

        DetailLabel(icon = R.drawable.ic_calendar, text = "Your nights")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            reservation.dates.sorted().forEach { date ->
                StatusPill(text = shortDate(date), tone = PillTone.Neutral)
            }
        }
        DetailLabel(icon = R.drawable.ic_tent, text = "Nights: ${reservation.nights()}")

        val price = campsite?.pricePerNight ?: 0.0
        if (price > 0) {
            HorizontalDivider(color = CampsiteTheme.colors.line)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Total", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                PriceText(price = price * reservation.nights(), suffix = " total", large = true)
            }
        }
    }
}

/**
 * A small icon followed by a line of text, for one detail in the booking card.
 *
 * @param icon the icon to show
 * @param text the words after the icon
 */
@Composable
private fun DetailLabel(@DrawableRes icon: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = CampsiteTheme.colors.muted,
            modifier = Modifier.size(16.dp)
        )
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * The words and colour for a reservation's status pill.
 *
 * @param status the saved status, such as "active" or "cancelled"
 * @return the label and the pill colour
 */
private fun statusLabel(status: String): Pair<String, PillTone> = when (status) {
    "active" -> "Confirmed" to PillTone.Primary
    "cancelled" -> "Cancelled" to PillTone.Danger
    "rejected" -> "Rejected" to PillTone.Danger
    else -> status.replaceFirstChar { it.uppercase() } to PillTone.Neutral
}

/**
 * Turns a yyyy-MM-dd date into a short label like "Wed, Jul 1".
 *
 * @param date the date as yyyy-MM-dd
 * @return the short label, or the date unchanged if it can't be read
 */
private fun shortDate(date: String): String =
    runCatching { LocalDate.parse(date).format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)) }
        .getOrDefault(date)
