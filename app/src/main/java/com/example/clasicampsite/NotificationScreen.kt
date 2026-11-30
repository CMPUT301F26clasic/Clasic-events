/**
 * Purpose: The Alerts screen from the Campsite design. Shows the user's in-app notifications,
 * newest first and split into Today and Earlier: lottery wins and losses (#5, US 01.03.01),
 * reservation updates, and messages between owners and campers (US 02.12.01, US 01.14.01).
 * Each card gets a coloured icon for its kind, and a win has a button to go pick dates.
 * Outstanding issues: There is no read/unread state saved, so "New" just means sent in the last
 * day.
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.ui.components.CapsLabel
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.theme.CampsiteTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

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
        )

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
                        AlertCard(notification, zone, today, onPickDates = { navController.navigate(it) })
                    }
                }
                if (earlierItems.isNotEmpty()) {
                    item { CapsLabel("Earlier", modifier = Modifier.padding(top = 4.dp)) }
                    items(earlierItems) { notification ->
                        AlertCard(notification, zone, today, onPickDates = { navController.navigate(it) })
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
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
 * One alert: a coloured icon, a bold title, the message, and when it was sent. A lottery win
 * also gets a "Pick dates" button.
 *
 * @param notification the notification's Firestore fields
 * @param zone the phone's time zone
 * @param today today's date, to show a time for today's alerts and a date for older ones
 * @param onPickDates called with the route to the date picking screen for a win
 */
@Composable
private fun AlertCard(notification: Map<String, Any?>, zone: ZoneId, today: LocalDate, onPickDates: (String) -> Unit) {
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
    val isNew = System.currentTimeMillis() - sentAt < 24L * 60 * 60 * 1000
    val campsiteName = notification["campsiteName"] as? String ?: ""
    val campsiteId = notification["campsiteId"] as? String ?: ""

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
                    Button(
                        onClick = { onPickDates(if (campsiteId.isNotBlank()) "available_dates/$campsiteId" else "reservations") },
                        modifier = Modifier.padding(top = 4.dp).height(40.dp).testTag("pickDatesButton"),
                    ) {
                        Text("Pick dates")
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
