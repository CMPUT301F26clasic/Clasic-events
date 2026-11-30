/**
 * Purpose: Shows a campsite owner every notification they have sent to their waitlists,
 * newest first, with how many entrants got each one and when (US 02.10.02).
 * Opened from My Campsites or the Notify Waitlist screen.
 * Outstanding issues: None known.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-27: "Let an owner see the notifications they have sent"
 *   (AI_Usage.md Claude #20)
 */
package com.example.clasicampsite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.clasicampsite.model.SentNotice
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.PillTone
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.components.StatusPill
import com.example.clasicampsite.ui.theme.CampsiteTheme

/**
 * The Sent Notifications screen. Reloads every time you open it.
 *
 * @param navController used to go back
 */
@Composable
fun SentNotificationsScreen(navController: NavController) {
    val viewModel: SentNotificationsViewModel = viewModel()
    LaunchedEffect(Unit) { viewModel.load() }

    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ScreenHeader(
            title = "Sent Notifications",
            subtitle = "Messages you sent to your waitlists",
            onBack = { navController.popBackStack() },
            titleTag = "sentNotificationsTitle",
        )

        when {
            viewModel.loading && viewModel.notices.isEmpty() -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Text("Loading...", color = CampsiteTheme.colors.muted)
            }
            viewModel.message.isNotEmpty() -> InfoCard {
                Text(viewModel.message, color = MaterialTheme.colorScheme.error)
            }
            viewModel.notices.isEmpty() -> InfoCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BellBadge()
                    Text(
                        "You haven't sent any notifications yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CampsiteTheme.colors.muted,
                        modifier = Modifier.testTag("noSentNotificationsText"),
                    )
                }
            }
            else -> {
                StatusPill(
                    text = if (viewModel.notices.size == 1) "1 message sent" else "${viewModel.notices.size} messages sent",
                    tone = PillTone.Neutral,
                )
                LazyColumn(
                    modifier = Modifier.weight(1f).testTag("sentNotificationsList"),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(viewModel.notices) { notice -> SentNoticeRow(notice) }
                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }
            }
        }
    }
}

/**
 * One card in the list: a bell, the message, how many entrants got it, and when.
 *
 * @param notice the sent notification to show
 */
@Composable
private fun SentNoticeRow(notice: SentNotice) {
    InfoCard(modifier = Modifier.testTag("sentNotificationItem")) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BellBadge()
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(notice.message, style = MaterialTheme.typography.bodyMedium)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusPill(text = notice.recipientsText(), tone = PillTone.Primary)
                    Text(
                        notice.timeText(),
                        style = MaterialTheme.typography.bodySmall,
                        color = CampsiteTheme.colors.muted,
                    )
                }
            }
        }
    }
}

/** A small pink circle with a bell in it, marking a notification. */
@Composable
private fun BellBadge() {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(CampsiteTheme.colors.highlightSoft),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_bell),
            contentDescription = null,
            tint = CampsiteTheme.colors.onHighlightSoft,
            modifier = Modifier.size(18.dp),
        )
    }
}
