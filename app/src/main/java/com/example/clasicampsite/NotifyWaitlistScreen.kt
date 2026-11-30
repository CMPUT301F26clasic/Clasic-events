/**
 * Purpose: The screen a campsite owner uses to send a notification to everyone on their
 * campsite's lottery waitlist (US 02.10.01). Opened from the owner's campsite screen.
 * Links to the Sent Notifications screen (US 02.10.02).
 * Outstanding issues: None known.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-27: Owner notifies the waitlist (AI_Usage.md Claude #22)
 * - Claude (Anthropic), 2026-11-29: "Make every screen match the full-design mockups" (Claude #28)
 */
package com.example.clasicampsite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.clasicampsite.model.WaitlistNotice
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.theme.CampsiteTheme

/**
 * The Notify Waitlist screen for the campsite with [campsiteId].
 *
 * @param navController used to go back and to open Sent Notifications
 * @param campsiteId the campsite whose waitlist gets the message
 */
@Composable
fun NotifyWaitlistScreen(navController: NavController, campsiteId: String) {
    val viewModel: NotifyWaitlistViewModel = viewModel()
    LaunchedEffect(campsiteId) { viewModel.start(campsiteId) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(
            title = "Notify waitlist",
            subtitle = viewModel.campsiteName.ifBlank { null },
            onBack = { navController.popBackStack() },
            titleTag = "notifyWaitlistTitle",
        )

        if (!viewModel.loaded) {
            Text("Loading...", color = CampsiteTheme.colors.muted)
            return@Column
        }

        InfoCard {
            val count = viewModel.waitlistUserIds.size
            Text(
                if (count == 1) "1 entrant on the waitlist" else "$count entrants on the waitlist",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.testTag("waitlistCountText"),
            )
            Text(
                "Everyone on this campsite's waitlist gets your message in their Alerts, " +
                    "except people who turned notifications off.",
                style = MaterialTheme.typography.bodySmall,
                color = CampsiteTheme.colors.muted,
            )
            OutlinedTextField(
                value = viewModel.message,
                onValueChange = { viewModel.message = it },
                label = { Text("Message") },
                supportingText = { Text("${viewModel.message.length}/${WaitlistNotice.MAX_LENGTH}") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag("waitlistMessageField"),
            )
        }

        Button(
            onClick = { viewModel.send() },
            enabled = viewModel.isOwner && !viewModel.sending,
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("sendWaitlistNotificationButton"),
        ) {
            Text(if (viewModel.sending) "Sending..." else "Send to waitlist")
        }
        Text(
            viewModel.status,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.testTag("notifyWaitlistStatus"),
        )
        TextButton(
            onClick = { navController.navigate("sent_notifications") },
            modifier = Modifier.testTag("viewSentNotificationsButton"),
        ) {
            Text("View sent notifications")
        }
    }
}
