/**
 * Purpose: Lets a campsite owner see who has reserved their campsite and send any of those
 * guests a message (US 02.12.01). Each guest is a card, as in the Campsite design.
 * Outstanding issues: Each guest is listed once per reservation.
 */
package com.example.clasicampsite

import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.Reservation
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.theme.CampsiteTheme
import kotlinx.coroutines.launch

/**
 * Owner screen listing the reservations for one campsite, with a button to message each guest.
 *
 * @param navController used to navigate back
 * @param campsiteId ID of the campsite whose reservations are shown
 * @param dbController data access used to load reservations and send messages
 */
@Composable
fun OwnerReservationsScreen(
    navController: NavController,
    campsiteId: String,
    dbController: DatabaseController = remember { DatabaseController() }
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val ownerId = remember {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
    }

    var reservations by remember { mutableStateOf<List<Reservation>>(emptyList()) }
    var names by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var loadError by remember { mutableStateOf<String?>(null) }

    /** the guest being messaged, as their device ID and name */
    var messageTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var isSending by remember { mutableStateOf(false) }
    var sendError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(campsiteId) {
        try {
            reservations = dbController.getReservationsForCampsite(campsiteId)
            names = reservations.map { it.userId }.distinct().associateWith { id ->
                dbController.getUser(id).name.ifBlank { "Unnamed guest" }
            }
        } catch (e: Exception) {
            loadError = "Failed to load reservations: ${e.localizedMessage}"
        }
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ScreenHeader(
            title = "Reservations",
            subtitle = "Message any of your guests",
            onBack = { navController.popBackStack() }
        )

        when {
            loadError != null -> Text(loadError!!, color = MaterialTheme.colorScheme.error)
            reservations.isEmpty() -> Text(
                "No reservations yet.",
                color = CampsiteTheme.colors.muted,
                modifier = Modifier.testTag("noReservationsText")
            )
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(reservations, key = { it.id }) { reservation ->
                    val name = names[reservation.userId] ?: "Guest"
                    InfoCard(modifier = Modifier.testTag("reservationRow")) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_profile),
                                    contentDescription = null,
                                    modifier = Modifier.padding(9.dp).size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${reservation.nights()} night(s) · ${reservation.dates.sorted().firstOrNull() ?: ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CampsiteTheme.colors.muted
                                )
                            }
                            FilledTonalButton(
                                onClick = { messageTarget = reservation.userId to name },
                                modifier = Modifier.testTag("messageButton")
                            ) { Text("Message") }
                        }
                    }
                }
            }
        }
    }

    messageTarget?.let { (recipientId, name) ->
        MessageReserverDialog(
            recipientName = name,
            isSending = isSending,
            error = sendError,
            onDismiss = { messageTarget = null; sendError = null },
            onSend = { text ->
                scope.launch {
                    isSending = true
                    sendError = null
                    try {
                        dbController.sendMessageToReserver(ownerId, campsiteId, recipientId, text)
                        messageTarget = null
                    } catch (e: Exception) {
                        sendError = e.localizedMessage
                    } finally {
                        isSending = false
                    }
                }
            }
        )
    }
}