/**
 * Purpose: Shows all the campsites an owner has made (US 02.03.01) and has a button
 * to add a new one (US 02.01.01). Laid out like the Campsite design's owner dashboard: a
 * header with "Add site", three counts (campsites, people in lotteries, bookings), shortcuts to
 * shared lotteries and sent notifications, and a photo card per campsite with Lottery, Bookings
 * and Edit buttons. Owners can open campsite details to view its QR code (US 02.02.01) and
 * message their guests (US 02.12.01).
 * Outstanding issues: The counts load one campsite at a time, so they can take a moment to show.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - ChatGPT (OpenAI), 2026-11-28: Asked ChatGPT to help implement campsite QR codes that link to
 *   campsite details, and to integrate the generated QR code into the app (AI_Usage.md ChatGPT #1)
 * - Claude (Anthropic), 2026-11-29: Cartoon campsite pictures (AI_Usage.md Claude #29)
 */
package com.example.clasicampsite

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.Campsite
import com.example.clasicampsite.ui.components.CampsitePhoto
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.PillChip
import com.example.clasicampsite.ui.components.PillTone
import com.example.clasicampsite.ui.components.PriceText
import com.example.clasicampsite.ui.components.RatingText
import com.example.clasicampsite.ui.components.RoundIconButton
import com.example.clasicampsite.ui.components.StatusPill
import com.example.clasicampsite.ui.theme.CampsiteTheme
import java.time.LocalDate

/**
 * The My Campsites screen. Reloads every time you come back to it.
 *
 * @param navController used to go back and to open each campsite's pages
 */
@Composable
fun MyCampsitesScreen(navController: NavController) {
    val viewModel: MyCampsitesViewModel = viewModel()
    val dbController = remember { DatabaseController() }
    val today = remember { LocalDate.now() }
    /** how many people are in each campsite's lottery, by campsite ID */
    var entrants by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    /** how many active bookings each campsite has, by campsite ID */
    var bookings by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    /** Runs each time the screen is shown, so a newly saved campsite appears. */
    LaunchedEffect(Unit) { viewModel.load() }

    /** the counts are extras, so a campsite that fails to load just counts as 0 */
    LaunchedEffect(viewModel.campsites) {
        entrants = viewModel.campsites.associate { site ->
            site.id to (runCatching { dbController.getLotteryEntrants(site.id).size }.getOrNull() ?: 0)
        }
        bookings = viewModel.campsites.associate { site ->
            site.id to (runCatching { dbController.getReservationsForCampsite(site.id).count { it.status == "active" } }.getOrNull() ?: 0)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RoundIconButton(
                icon = R.drawable.ic_back,
                contentDescription = "Back",
                onClick = { navController.popBackStack() },
                modifier = Modifier.testTag("backButton"),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("Owner dashboard", style = MaterialTheme.typography.bodySmall, color = CampsiteTheme.colors.muted)
                Text(
                    "My Campsites",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("myCampsitesTitle"),
                )
            }
            Button(
                onClick = { navController.navigate("campsite_form") },
                modifier = Modifier.height(44.dp).testTag("registerCampsiteButton"),
            ) {
                Icon(painter = painterResource(R.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Add site", modifier = Modifier.padding(start = 6.dp))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(viewModel.campsites.size, "Campsites", Modifier.weight(1f))
            StatTile(entrants.values.sum(), "In lotteries", Modifier.weight(1f))
            StatTile(bookings.values.sum(), "Bookings", Modifier.weight(1f))
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                PillChip(
                    label = "Shared lottery",
                    selected = false,
                    icon = R.drawable.ic_people,
                    onClick = { navController.navigate("shared_lottery") },
                    modifier = Modifier.testTag("createSharedLotteryNavButton"),
                )
            }
            /** US 02.10.02: every notification this owner has sent to their waitlists */
            item {
                PillChip(
                    label = "Sent notifications",
                    selected = false,
                    icon = R.drawable.ic_bell,
                    onClick = { navController.navigate("sent_notifications") },
                    modifier = Modifier.testTag("sentNotificationsButton"),
                )
            }
        }

        when {
            viewModel.loading && viewModel.campsites.isEmpty() -> Text("Loading...", color = CampsiteTheme.colors.muted)
            viewModel.message.isNotEmpty() -> Text(viewModel.message, color = MaterialTheme.colorScheme.error)
            viewModel.campsites.isEmpty() -> InfoCard {
                Text(
                    "You haven't registered any campsites yet.",
                    color = CampsiteTheme.colors.muted,
                    modifier = Modifier.testTag("noCampsitesText"),
                )
            }
            else -> LazyColumn(
                modifier = Modifier.weight(1f).testTag("myCampsitesList"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(viewModel.campsites, key = { it.id }) { campsite ->
                    OwnerCampsiteCard(
                        campsite = campsite,
                        badge = lotteryBadge(campsite, entrants[campsite.id], today),
                        onClick = { navController.navigate("campsite_form/${campsite.id}") },
                        onViewDetails = { navController.navigate("campsite_detail/${campsite.id}") },
                        onViewSchedule = { navController.navigate("owner_schedule/${campsite.id}") },
                        onManageLottery = { navController.navigate("manage_lottery/${campsite.id}") },
                        onReservations = { navController.navigate("owner_reservations/${campsite.id}") },
                    )
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

/**
 * The pill on a campsite's photo saying how its lottery is going.
 *
 * @param campsite the campsite
 * @param entrants how many people have joined its lottery, or null if not loaded yet
 * @param today today's date
 * @return the pill's words and colours
 */
private fun lotteryBadge(campsite: Campsite, entrants: Int?, today: LocalDate): Pair<String, PillTone> {
    val count = entrants?.let { " · $it entered" } ?: ""
    return when {
        campsite.lotteryResolved -> "Draw done · ${campsite.winners.size} winners" to PillTone.Neutral
        campsite.isLotteryOpen(today) -> "Lottery open$count" to PillTone.Highlight
        else -> "Lottery closed$count" to PillTone.Neutral
    }
}

/**
 * One of the three counts at the top: a big number over a small word.
 *
 * @param value the number
 * @param label the word under it
 * @param modifier extra modifiers such as weight
 */
@Composable
private fun StatTile(value: Int, label: String, modifier: Modifier = Modifier) {
    InfoCard(modifier = modifier) {
        Text(value.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = CampsiteTheme.colors.muted)
    }
}

/**
 * One campsite card: its photo with a lottery pill, its name, place, rating and price, then
 * Lottery, Bookings and Edit buttons, and links to its details (with the QR code) and its guests.
 * Tapping the card itself runs [onClick].
 *
 * @param campsite the campsite shown on the card
 * @param badge the pill on the photo and its colours
 * @param onClick opens the campsite to view or edit it
 * @param onViewDetails opens its details page with the QR code (US 02.02.01)
 * @param onViewSchedule opens its bookings and reservations
 * @param onManageLottery opens its lottery, to set the winners and draw them (US 02.05.01)
 * @param onReservations opens its guests, to message one of them (US 02.12.01)
 */
@Composable
private fun OwnerCampsiteCard(
    campsite: Campsite,
    badge: Pair<String, PillTone>,
    onClick: () -> Unit,
    onViewDetails: () -> Unit,
    onViewSchedule: () -> Unit,
    onManageLottery: () -> Unit,
    onReservations: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag("myCampsiteItem"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, CampsiteTheme.colors.line),
    ) {
        Box {
            CampsitePhoto(
                image = campsite.image,
                sceneKey = campsite.id,
                contentDescription = "Photo of ${campsite.name}",
                modifier = Modifier.fillMaxWidth().height(120.dp),
            )
            StatusPill(
                text = badge.first,
                tone = badge.second,
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
            )
        }
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    campsite.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val details = listOf(campsite.location, "up to ${campsite.maxOccupancy}").filter { it.isNotBlank() }.joinToString(" · ")
                RatingText(rating = campsite.rating, prefix = "$details ·")
            }
            PriceText(price = campsite.pricePerNight)
        }
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onManageLottery,
                modifier = Modifier.weight(1f).height(40.dp).testTag("manageLotteryButton_${campsite.id}"),
            ) {
                Text("Lottery", maxLines = 1)
            }
            Button(
                onClick = onViewSchedule,
                modifier = Modifier.weight(1f).height(40.dp).testTag("viewScheduleButton"),
            ) {
                Text("Bookings", maxLines = 1)
            }
            OutlinedButton(
                onClick = onClick,
                modifier = Modifier.weight(1f).height(40.dp).testTag("editCampsiteButton_${campsite.id}"),
            ) {
                Text("Edit", maxLines = 1)
            }
        }
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TextButton(
                onClick = onViewDetails,
                modifier = Modifier.testTag("viewCampsiteDetailsButton_${campsite.id}"),
            ) {
                Text("Details & QR code")
            }
            TextButton(
                onClick = onReservations,
                modifier = Modifier.testTag("viewReservationsButton"),
            ) {
                Icon(painter = painterResource(R.drawable.ic_message), contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Message guests", modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}
