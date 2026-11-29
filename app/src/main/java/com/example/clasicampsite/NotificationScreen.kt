/**
 * Purpose: Shows the in-app notifications sent to this user, newest first (US 01.05.01):
 * lottery results and messages from campsite owners.
 * Outstanding issues: None known.
 */
package com.example.clasicampsite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.clasicampsite.data.DatabaseController
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The Notifications screen for the person using this device.
 *
 * @param navController used to navigate back
 * @param dbController where the notifications are loaded from
 */
@Composable
fun NotificationScreen(
    navController: NavController,
    dbController: DatabaseController = remember { DatabaseController() }
) {
    val context = LocalContext.current
    var notifications by remember { mutableStateOf<List<DatabaseController.UserNotification>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    LaunchedEffect(Unit) {
        try {
            notifications = dbController.getNotificationsForUser(AdminAccess.deviceId(context))
        } catch (e: Exception) {
            errorMessage = "Failed to load notifications: ${e.localizedMessage}"
        } finally {
            isLoading = false
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = { navController.popBackStack() },
            modifier = Modifier.testTag("backButton")
        ) {
            Text("Back")
        }

        Text("Notifications", fontSize = 24.sp)

        when {
            isLoading -> CircularProgressIndicator()
            errorMessage != null -> Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
            notifications.isEmpty() -> Text(
                "No notifications yet.",
                modifier = Modifier.testTag("noNotificationsText")
            )
            else -> LazyColumn(
                modifier = Modifier.testTag("notificationList"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(notifications) { _, notification ->
                    Card(Modifier.fillMaxWidth().testTag("notificationItem")) {
                        Column(Modifier.padding(12.dp)) {
                            Text(notification.message)
                            Text(
                                dateFormat.format(Date(notification.sentAt)),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}