/**
 * Purpose: The Alerts screen from the Campsite design. Shows the user's in-app notifications,
 * newest first and split into Today and Earlier: lottery wins and losses (#5, US 01.03.01),
 * reservation updates, and messages between owners and campers (US 02.12.01, US 01.14.01).
 * Each card gets a coloured icon for its kind. A win the user hasn't booked yet has buttons to
 * pick dates or decline the spot (US 01.04.01, US 01.04.03). Unread alerts say NEW until the user
 * taps Mark all read.
 * Outstanding issues: Alerts sent before read/unread was added show as NEW until marked read.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-27: Owner notifies the waitlist (AI_Usage.md Claude #22)
 * - Claude (Anthropic), 2026-11-30: Alerts: Mark all read and Decline (AI_Usage.md Claude #35)
 * - Gemini (Google), 2026-11-30: "I want to add notifications when campsite is won or lost (#5),
 *   owner booked dates (#25), and owner past/active/cancelled reservations (#26)" (AI_Usage.md
 *   Gemini)
 */
package com.example.clasicampsite

import android.provider.Settings
import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.Reservation
import com.example.clasicampsite.ui.components.CapsLabel
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.theme.CampsiteTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * Shows this user's notifications, newest first, like lottery wins and losses (US 01.03.01).
 *
 * @param navController used to go back or open date picking for a win
 * @param deviceId the device ID of the user whose notifications are shown, or "" for this phone
 * @param dbController where the notifications are loaded from
 */

/**
 * The following notification loading and list UI are from Google, Gemini,
 * "Add notifications when campsite is won or lost (#5)", 2026-11-30
 */
@Composable
fun NotificationScreen(
    navController: NavController,
    deviceId: String = "",
    dbController: DatabaseController = remember { DatabaseController() },
) {
    var notifications by remember { mutableStateOf<List<Map<String, Any?>>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    /** lotteries this user won and hasn't booked or declined yet (US 01.04.01) */
    var openWins by remember { mutableStateOf<Set<String>>(emptySet()) }
    /** wins declined on this screen, so their card can say so (US 01.04.03) */
    var declinedHere by remember { mutableStateOf<Set<String>>(emptySet()) }
    /** the win (lottery ID and campsite name) waiting for the user to confirm Decline */
    var declineTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    val coroutineScope = rememberCoroutineScope()

    /**
     * The app's "notifications" route doesn't pass an ID, so fall back to this phone's ID
     * (the same ID the rest of the app uses to identify users, US 01.09.01).
     */
    val context = LocalContext.current
    val userId = remember(deviceId) {
        deviceId.ifBlank {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: ""
        }
    }

    LaunchedEffect(userId) {
        try {
            isLoading = true
            notifications = dbController.getNotifications(userId)
            openWins = runCatching {
                val reservations = dbController.getReservationsForUser(userId)
                dbController.getWonLotteriesForUser(userId)
                    .filter { it.isWinner(userId) && !Reservation.hasActiveReservationFor(reservations, it.id) }
                    .map { it.id }
                    .toSet()
            }.getOrDefault(emptySet())
        } catch (_: Exception) {
            notifications = emptyList()
        } finally {
            isLoading = false
        }
    }

    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zone) }
    val (todayItems, earlierItems) = notifications.partition { sentDay(it, zone) == today }

    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(
            title = "Alerts",
            onBack = { navController.popBackStack() },
            titleTag = "notificationsTitle",
        ) {
            if (notifications.any { it["read"] != true }) {
                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            runCatching { dbController.markNotificationsRead(userId) }
                                .onSuccess { notifications = notifications.map { it + ("read" to true) } }
                        }
                    },
                    modifier = Modifier.testTag("markAllReadButton"),
                ) {
                    Text("Mark all read")
                }
            }
        }

        when {
            isLoading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Text("Loading notifications...", color = CampsiteTheme.colors.muted)
            }
            notifications.isEmpty() -> InfoCard {
                Text(
                    text = "No notifications yet.",
                    color = CampsiteTheme.colors.muted,
                    modifier = Modifier.testTag("emptyNotificationsText"),
                )
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).testTag("notificationsList"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (todayItems.isNotEmpty()) {
                    item { CapsLabel("Today") }
                    items(todayItems) { notification ->
                        AlertCard(
                            notification, zone, today, openWins, declinedHere,
                            onPickDates = { navController.navigate(it) },
                            onDecline = { id, name -> declineTarget = id to name },
                        )
                    }
                }
                if (earlierItems.isNotEmpty()) {
                    item { CapsLabel("Earlier", modifier = Modifier.padding(top = 4.dp)) }
                    items(earlierItems) { notification ->
                        AlertCard(
                            notification, zone, today, openWins, declinedHere,
                            onPickDates = { navController.navigate(it) },
                            onDecline = { id, name -> declineTarget = id to name },
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }

    /** US 01.04.03: confirm before giving up a won spot */
    declineTarget?.let { (lotteryId, name) ->
        AlertDialog(
            onDismissRequest = { declineTarget = null },
            title = { Text("Decline your spot?") },
            text = {
                Text("You'll give up your spot" + (if (name.isNotBlank()) " at $name" else "") + ". You can't undo this.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        declineTarget = null
                        coroutineScope.launch {
                            runCatching { dbController.declineLottery(lotteryId, userId) }
                                .onSuccess {
                                    openWins = openWins - lotteryId
                                    declinedHere = declinedHere + lotteryId
                                }
                        }
                    },
                    modifier = Modifier.testTag("confirmDeclineWinButton"),
                ) {
                    Text("Decline", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { declineTarget = null }) {
                    Text("Keep it")
                }
            },
        )
    }
}

/** The kinds of alert, each with its own title, icon and colours. */
private enum class AlertKind { Won, NotSelected, Confirmed, Cancelled, Message, Shared, Other }

/**
 * Works out what kind of alert a notification is from its type and words.
 *
 * @param notification the notification's Firestore fields
 * @return the kind of alert
 */
private fun alertKind(notification: Map<String, Any?>): AlertKind {
    val message = (notification["message"] as? String ?: "").lowercase(Locale.US)
    return when {
        notification["type"] == "owner_message" || notification["type"] == "entrant_message" ||
            notification["type"] == "waitlist_notice" -> AlertKind.Message
        notification["type"] == "shared_lottery" -> AlertKind.Shared
        "not selected" in message -> AlertKind.NotSelected
        "won" in message -> AlertKind.Won
        "cancel" in message || "reject" in message -> AlertKind.Cancelled
        "confirmed" in message -> AlertKind.Confirmed
        else -> AlertKind.Other
    }
}

/**
 * The day a notification was sent.
 *
 * @param notification the notification's Firestore fields
 * @param zone the phone's time zone
 * @return the day it was sent
 */
private fun sentDay(notification: Map<String, Any?>, zone: ZoneId): LocalDate =
    Instant.ofEpochMilli((notification["sentAt"] as? Long) ?: 0L).atZone(zone).toLocalDate()

/**
 * One alert: a coloured icon, a bold title, the message, and when it was sent. A win the user
 * hasn't booked or declined yet also gets "Pick dates" and "Decline" buttons.
 *
 * @param notification the notification's Firestore fields
 * @param zone the phone's time zone
 * @param today today's date, to show a time for today's alerts and a date for older ones
 * @param openWins IDs of lotteries this user won and hasn't booked or declined
 * @param declinedHere IDs of lotteries declined on this screen
 * @param onPickDates called with the route to the date picking screen for a win
 * @param onDecline called with the lottery ID and campsite name when Decline is tapped
 */
@Composable
private fun AlertCard(
    notification: Map<String, Any?>,
    zone: ZoneId,
    today: LocalDate,
    openWins: Set<String>,
    declinedHere: Set<String>,
    onPickDates: (String) -> Unit,
    onDecline: (String, String) -> Unit,
) {
    val kind = alertKind(notification)
    val scheme = MaterialTheme.colorScheme
    val extras = CampsiteTheme.colors
    val (title, icon) = when (kind) {
        AlertKind.Won -> "You won a lottery" to R.drawable.ic_trophy
        AlertKind.NotSelected -> "Not selected this time" to R.drawable.ic_close
        AlertKind.Confirmed -> "Reservation confirmed" to R.drawable.ic_check
        AlertKind.Cancelled -> "Reservation update" to R.drawable.ic_close
        AlertKind.Message -> (if (notification["type"] == "entrant_message") "Message from a camper" else "Message from the owner") to R.drawable.ic_message
        AlertKind.Shared -> "Shared lottery" to R.drawable.ic_people
        AlertKind.Other -> "Notification" to R.drawable.ic_bell
    }
    val (background, content) = when (kind) {
        AlertKind.Won -> extras.highlight to extras.onHighlight
        AlertKind.Confirmed -> scheme.primaryContainer to scheme.onPrimaryContainer
        AlertKind.Cancelled -> scheme.errorContainer to scheme.onErrorContainer
        AlertKind.Shared -> extras.highlightSoft to extras.onHighlightSoft
        else -> extras.neutral to extras.onNeutral
    }
    val sentAt = (notification["sentAt"] as? Long) ?: 0L
    val sent = Instant.ofEpochMilli(sentAt).atZone(zone)
    val whenText = if (sent.toLocalDate() == today) {
        sent.format(DateTimeFormatter.ofPattern("h:mm a", Locale.US))
    } else {
        sent.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))
    }
    /** NEW until the user taps Mark all read */
    val isNew = notification["read"] != true
    val campsiteName = notification["campsiteName"] as? String ?: ""
    val campsiteId = notification["campsiteId"] as? String ?: ""
    /** single-campsite lotteries use the campsite's ID; shared ones save their own lottery ID */
    val lotteryId = (notification["lotteryId"] as? String)?.ifBlank { null } ?: campsiteId

    InfoCard(modifier = Modifier.testTag("notificationItem")) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AlertIcon(icon = icon, background = background, content = content)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f, fill = false))
                    if (isNew) {
                        Text("● NEW", style = MaterialTheme.typography.labelSmall, color = extras.onHighlightSoft)
                    }
                }
                Text(
                    text = notification["message"] as? String ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extras.muted,
                )
                Text(
                    text = listOf(campsiteName, whenText).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.muted.copy(alpha = 0.8f),
                )
                if (kind == AlertKind.Won) {
                    when {
                        /** older alerts don't say which lottery, so they just open Trips */
                        lotteryId.isBlank() -> Button(
                            onClick = { onPickDates("reservations") },
                            modifier = Modifier.padding(top = 4.dp).height(40.dp).testTag("pickDatesButton"),
                        ) {
                            Text("Pick dates")
                        }
                        lotteryId in declinedHere -> Text(
                            "You gave up this spot.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.muted,
                            modifier = Modifier.testTag("declinedWinText"),
                        )
                        /** US 01.04.01 pick nights, US 01.04.03 or give the spot up */
                        lotteryId in openWins -> Row(
                            modifier = Modifier.padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { onPickDates("available_dates/$lotteryId") },
                                modifier = Modifier.height(40.dp).testTag("pickDatesButton"),
                            ) {
                                Text("Pick dates")
                            }
                            OutlinedButton(
                                onClick = { onDecline(lotteryId, campsiteName) },
                                modifier = Modifier.height(40.dp).testTag("declineWinButton"),
                            ) {
                                Text("Decline")
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The round coloured icon at the start of an alert.
 *
 * @param icon the icon
 * @param background the circle's colour
 * @param content the icon's colour
 */
@Composable
private fun AlertIcon(@DrawableRes icon: Int, background: Color, content: Color) {
    Box(
        modifier = Modifier.size(42.dp).clip(CircleShape).background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painter = painterResource(icon), contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
    }
}
