/**
 * Purpose: Shows the app's policy and guidelines, one rule per card.
 * Outstanding issues: None.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-29: Profile and admin screen redesign (AI_Usage.md Claude #30)
 */
package com.example.clasicampsite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.theme.CampsiteTheme

/** Each rule's heading and what it says. */
private val rules = listOf(
    "Fair lotteries" to "Winners are drawn at random after registration closes, so it doesn't matter when you join the waiting list.",
    "One entry per person" to "You are identified by your device. Join each lottery once for yourself and your group.",
    "Reserving" to "If you win, read and accept the campsite's rules before you confirm. If you change your mind, decline so someone else can have the spot.",
    "Your information" to "We store your name, email, phone and notification setting. You can edit or delete your profile at any time.",
    "Removal" to "Admins may remove campsites, images or profiles that break these guidelines.",
)

/**
 * The app policy and guidelines screen.
 *
 * @param navController used to go back
 */
@Composable
fun PolicyScreen(navController: NavController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ScreenHeader(
            title = "App policy and guidelines",
            onBack = { navController.popBackStack() },
            titleTag = "policyTitle",
        )
        for ((heading, body) in rules) {
            InfoCard {
                Text(heading, style = MaterialTheme.typography.titleMedium)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = CampsiteTheme.colors.muted)
            }
        }
    }
}