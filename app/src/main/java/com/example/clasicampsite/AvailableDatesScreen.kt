/**
 * Purpose: Lets a lottery winner see the dates they can book (US 01.04.01), choose a campsite and
 * dates when the lottery has more than one campsite (US 01.04.02), reserve them, or decline the
 * reservation (US 01.04.03). Before reserving, the winner has to confirm they read the campsite
 * rules and policies (US 02.11.01): the owner's own rules for that campsite plus the app's rules.
 * A winner can only book once per lottery. The nights are
 * shown on an availability calendar.
 * Outstanding issues: None.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-03: "Show a lottery winner the dates they can reserve"
 *   (AI_Usage.md Claude #8)
 * - Claude (Anthropic), 2026-11-06: "Let a winner of a multi-campsite lottery choose a campsite
 *   and dates and reserve them" (AI_Usage.md Claude #9)
 * - Claude (Anthropic), 2026-11-06: "Let a winner decline their reservation" (AI_Usage.md Claude
 *   #10)
 * - Claude (Anthropic), 2026-11-25: "Make entrants accept the campsite rules before reserving"
 *   (AI_Usage.md Claude #16)
 * - Claude (Anthropic), 2026-11-29: Cartoon campsite pictures (AI_Usage.md Claude #29)
 */
package com.example.clasicampsite

import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.Lottery
import com.example.clasicampsite.model.Reservation
import com.example.clasicampsite.ui.components.AvailabilityCalendar
import com.example.clasicampsite.ui.components.BottomActionBar
import com.example.clasicampsite.ui.components.CampsitePhoto
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.PriceText
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.components.formatPrice
import com.example.clasicampsite.ui.theme.CampsiteTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The app-wide rules every winner accepts before reserving (US 02.11.01). A campsite's own rules
 * from its owner are shown above these.
 */
private val CAMPSITE_RULES = listOf(
    "Check-in is after 2 PM and check-out is before 11 AM.",
    "Quiet hours are from 10 PM to 7 AM.",
    "Do not go over the campsite's maximum number of guests.",
    "Keep food locked away from wildlife and pack out your garbage.",
    "Fires only in the fire pit, and follow any fire bans.",
    "Cancel in the app if you can't come, so someone else can have the spot.",
)

/**
 * The Available Dates screen, where a lottery winner picks a campsite and dates and reserves
 * them, or declines. It follows the Campsite design: campsite cards at the top, the free nights as
 * chips, the rules box, and a bottom bar with the total and the Reserve button. Reserve only turns on once dates are picked and the rules box is ticked.
 * Right before saving, the booked dates are loaded again in case someone else just took them,
 * and the screen change after saving is done on the main thread.
 *
 * @param navController used to go back and to open the confirmation after reserving
 * @param lotteryId the Firestore ID of the lottery the user won
 * @param dbController where the lottery, campsites and reservations are loaded from and saved
 */
@Composable
fun AvailableDatesScreen(
    navController: NavController,
    lotteryId: String,
    dbController: DatabaseController = remember { DatabaseController() }
) {
    val context = LocalContext.current
    val deviceId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    /** Dispatchers.Main keeps screen updates on the main thread; in tests they could otherwise run on Firestore's thread and crash */
    val coroutineScope = rememberCoroutineScope { Dispatchers.Main }

    var lottery by remember { mutableStateOf<Lottery?>(null) }
    var campsiteNames by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var campsitePrices by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
    var campsiteImages by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    /** each campsite's own rules and cancellation policy, written by its owner (US 02.11.01) */
    var campsiteRules by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var selectedCampsiteId by remember { mutableStateOf("") }
    var bookedDates by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedDates by remember { mutableStateOf<List<String>>(emptyList()) }

    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var bookingMessage by remember { mutableStateOf("") }
    var showDeclineDialog by remember { mutableStateOf(false) }
    var acceptedRules by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var alreadyReserved by remember { mutableStateOf(false) }

    LaunchedEffect(lotteryId) {
        /** run on the main thread: in tests this could otherwise carry on on Firestore's thread and crash the screen */
        withContext(Dispatchers.Main) {
            try {
                val loaded = dbController.getLottery(lotteryId)
                if (loaded == null) {
                    errorMessage = "Lottery not found."
                } else {
                    lottery = loaded
                    val campsites = loaded.campsiteIds.associateWith { id ->
                        try {
                            dbController.getCampsite(id)
                        } catch (e: Exception) {
                            null
                        }
                    }
                    campsiteNames = campsites.mapValues { (id, campsite) -> campsite?.name ?: id }
                    campsitePrices = campsites.mapValues { (_, campsite) -> campsite?.pricePerNight ?: 0.0 }
                    campsiteImages = campsites.mapValues { (_, campsite) -> campsite?.image ?: "" }
                    campsiteRules = campsites.mapValues { (_, campsite) -> campsite?.rules ?: "" }
                    selectedCampsiteId = loaded.campsiteIds.firstOrNull() ?: ""
                    alreadyReserved = Reservation.hasActiveReservationFor(
                        dbController.getReservationsForUser(deviceId), loaded.id
                    )
                }
            } catch (e: Exception) {
                errorMessage = "Failed to load lottery: ${e.localizedMessage}"
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(selectedCampsiteId) {
        /** run on the main thread: in tests this could otherwise carry on on Firestore's thread and crash the screen */
        withContext(Dispatchers.Main) {
            if (selectedCampsiteId.isNotBlank()) {
                try {
                    bookedDates = Reservation.bookedDates(dbController.getReservationsForCampsite(selectedCampsiteId))
                } catch (e: Exception) {
                    /** shown under the Reserve button, so the rest of the screen stays */
                    bookingMessage = "Failed to load booked dates: ${e.localizedMessage}"
                }
            }
        }
    }

    val currentLottery = lottery
    val canBook = currentLottery != null && !isLoading && errorMessage == null &&
        !currentLottery.hasDeclined(deviceId) && currentLottery.isWinner(deviceId) && !alreadyReserved
    val nightlyPrice = campsitePrices[selectedCampsiteId] ?: 0.0

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ScreenHeader(
                title = "Pick your nights",
                subtitle = currentLottery?.let { "${it.title} · you won" },
                onBack = { navController.popBackStack() }
            )

            if (isLoading) {
                CircularProgressIndicator()
            } else if (errorMessage != null) {
                Text(errorMessage ?: "", color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("errorText"))
            } else if (currentLottery != null) {
                if (currentLottery.hasDeclined(deviceId)) {
                    InfoCard { Text("You declined this lottery.", modifier = Modifier.testTag("declinedText")) }
                } else if (!currentLottery.isWinner(deviceId)) {
                    InfoCard { Text("You did not win this lottery.", modifier = Modifier.testTag("notWinnerText")) }
                } else if (alreadyReserved) {
                    InfoCard {
                        Text(
                            "You already reserved nights from this lottery. You can see them in Reservations.",
                            modifier = Modifier.testTag("alreadyReservedText")
                        )
                    }
                } else {
                    /** one card per campsite in the lottery (US 01.04.02); a single campsite just shows its name */
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        currentLottery.campsiteIds.forEach { id ->
                            val isPicked = id == selectedCampsiteId
                            Surface(
                                onClick = {
                                    if (currentLottery.hasMultipleCampsites()) {
                                        selectedCampsiteId = id
                                        selectedDates = emptyList()
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("campsite_$id"),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    if (isPicked) 2.dp else 1.dp,
                                    if (isPicked) MaterialTheme.colorScheme.primary else CampsiteTheme.colors.line
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CampsitePhoto(
                                        image = campsiteImages[id] ?: "",
                                        sceneKey = id,
                                        modifier = Modifier.size(44.dp).clip(MaterialTheme.shapes.small)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            campsiteNames[id] ?: id,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${formatPrice(campsitePrices[id] ?: 0.0)} / night",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CampsiteTheme.colors.muted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    InfoCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Your dates", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text("Tap nights to add", style = MaterialTheme.typography.bodySmall, color = CampsiteTheme.colors.muted)
                        }
                        val dates = currentLottery.freeDates(today, bookedDates)
                        if (dates.isEmpty()) {
                            Text("No dates are left.", modifier = Modifier.testTag("noDatesText"))
                        }
                        /** calendar of the lottery's nights: free ones can be picked, booked ones are crossed out */
                        AvailabilityCalendar(
                            lotteryDates = currentLottery.availableDates,
                            freeDates = dates,
                            bookedDates = bookedDates,
                            selectedDates = selectedDates,
                            onToggle = { date ->
                                selectedDates = if (date in selectedDates) selectedDates - date else selectedDates + date
                            },
                            modifier = Modifier.testTag("datesList")
                        )
                    }

                    InfoCard {
                        Text(
                            "Read the campsite rules and policies",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier.clickable { showRulesDialog = true }.testTag("viewRulesLink")
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { acceptedRules = !acceptedRules }
                                .testTag("acceptRulesCheckbox")
                        ) {
                            Checkbox(checked = acceptedRules, onCheckedChange = null)
                            Text(
                                "I have read and accept the campsite rules and policies",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }

                    TextButton(
                        onClick = { showDeclineDialog = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().testTag("declineButton")
                    ) {
                        Text("Decline my spot")
                    }
                }
            }

            if (bookingMessage.isNotBlank()) {
                Text(bookingMessage, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("bookingMessage"))
            }
        }

        if (canBook && currentLottery != null) {
            BottomActionBar {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${selectedDates.size} night(s) selected",
                        style = MaterialTheme.typography.bodySmall,
                        color = CampsiteTheme.colors.muted,
                        modifier = Modifier.testTag("selectedCountText")
                    )
                    PriceText(price = nightlyPrice * selectedDates.size, suffix = " total", large = true)
                }
                Button(
                    enabled = Reservation.canReserve(selectedDates, acceptedRules) && !isSaving,
                    onClick = {
                        coroutineScope.launch {
                            try {
                                isSaving = true
                                bookingMessage = ""
                                val latestBooked = Reservation.bookedDates(
                                    dbController.getReservationsForCampsite(selectedCampsiteId)
                                )
                                if (selectedDates.any { it in latestBooked }) {
                                    bookedDates = latestBooked
                                    selectedDates = selectedDates.filter { it !in latestBooked }
                                    bookingMessage = "Someone just booked one of those dates. Please pick again."
                                } else {
                                    val reservation = Reservation(
                                        lotteryId = currentLottery.id,
                                        campsiteId = selectedCampsiteId,
                                        campsiteName = campsiteNames[selectedCampsiteId] ?: selectedCampsiteId,
                                        userId = deviceId,
                                        dates = selectedDates.sorted(),
                                    )
                                    dbController.saveReservation(reservation)
                                    alreadyReserved = true
                                    dbController.sendNotification(
                                        deviceId,
                                        "Your reservation at ${reservation.campsiteName} is confirmed for ${reservation.dates.joinToString(", ")}."
                                    )
                                    withContext(Dispatchers.Main) {
                                        navController.navigate("reservation_confirmation/${reservation.id}")
                                    }
                                }
                            } catch (e: Exception) {
                                bookingMessage = "Failed to reserve: ${e.localizedMessage}"
                            } finally {
                                isSaving = false
                            }
                        }
                    },
                    modifier = Modifier.height(52.dp).testTag("reserveButton")
                ) {
                    Text(if (isSaving) "Reserving..." else "Reserve")
                }
            }
        }
    }

    if (showRulesDialog) {
        AlertDialog(
            onDismissRequest = { showRulesDialog = false },
            title = { Text("Campsite rules and policies") },
            text = {
                val ownerRules = (campsiteRules[selectedCampsiteId] ?: "").lines()
                    .map { it.trim().removePrefix("•").removePrefix("-").trim() }
                    .filter { it.isNotBlank() }
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).testTag("rulesText"),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (ownerRules.isNotEmpty()) {
                        Text("From the campsite owner", style = MaterialTheme.typography.titleSmall)
                        ownerRules.forEach { rule ->
                            Text("• $rule", modifier = Modifier.testTag("ownerRule"))
                        }
                        Text(
                            "App rules",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    CAMPSITE_RULES.forEach { rule -> Text("• $rule") }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRulesDialog = false
                        acceptedRules = true
                    },
                    modifier = Modifier.testTag("acceptRulesButton")
                ) {
                    Text("I accept")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showRulesDialog = false
                        navController.navigate("policy")
                    },
                    modifier = Modifier.testTag("policyLink")
                ) {
                    Text("Full app policy")
                }
            }
        )
    }

    if (showDeclineDialog) {
        AlertDialog(
            onDismissRequest = { showDeclineDialog = false },
            title = { Text("Decline this reservation?") },
            text = { Text("You will give up your spot in this lottery.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeclineDialog = false
                        coroutineScope.launch {
                            try {
                                dbController.declineLottery(lotteryId, deviceId)
                                lottery = lottery?.let { it.copy(declined = it.declined + deviceId) }
                            } catch (e: Exception) {
                                bookingMessage = "Failed to decline: ${e.localizedMessage}"
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirmDeclineButton")
                ) {
                    Text("Decline")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeclineDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
