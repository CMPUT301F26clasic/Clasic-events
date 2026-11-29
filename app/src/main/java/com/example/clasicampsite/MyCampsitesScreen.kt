/**
 * Purpose: Shows all the campsites an owner has made (US 02.03.01) and has a button
 * to add a new one (US 02.01.01). Owners can open campsite details to view its QR code
 * (US 02.02.01). Styled like the Campsite design's owner screen, with each campsite as a card.
 * Outstanding issues: None right now.
 */
package com.example.clasicampsite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.clasicampsite.model.Campsite
import com.example.clasicampsite.ui.components.CampsitePhoto
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.components.formatPrice
import com.example.clasicampsite.ui.theme.CampsiteTheme

/**
 * The My Campsites screen. Reloads every time you come back to it.
 *
 * @param navController used to go back and to open each campsite's pages
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyCampsitesScreen(navController: NavController) {
    val viewModel: MyCampsitesViewModel = viewModel()

    /** Runs each time the screen is shown, so a newly saved campsite appears. */
    LaunchedEffect(Unit) { viewModel.load() }

    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ScreenHeader(
            title = "My Campsites",
            titleTag = "myCampsitesTitle",
            onBack = { navController.popBackStack() },
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { navController.navigate("campsite_form") },
                modifier = Modifier.testTag("registerCampsiteButton"),
            ) {
                Icon(painter = painterResource(R.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Register a campsite", modifier = Modifier.padding(start = 6.dp))
            }
            FilledTonalButton(
                onClick = { navController.navigate("shared_lottery") },
                modifier = Modifier.testTag("createSharedLotteryNavButton"),
            ) {
                Text("Create a shared lottery")
            }
            /** US 02.10.02: every notification this owner has sent to their waitlists */
            FilledTonalButton(
                onClick = { navController.navigate("sent_notifications") },
                modifier = Modifier.testTag("sentNotificationsButton"),
            ) {
                Text("Sent notifications")
            }
        }

        when {
            viewModel.loading && viewModel.campsites.isEmpty() -> Text("Loading...", color = CampsiteTheme.colors.muted)
            viewModel.message.isNotEmpty() -> Text(viewModel.message, color = MaterialTheme.colorScheme.error)
            viewModel.campsites.isEmpty() -> Text(
                "You haven't registered any campsites yet.",
                color = CampsiteTheme.colors.muted,
                modifier = Modifier.testTag("noCampsitesText"),
            )
            else -> LazyColumn(
                modifier = Modifier.weight(1f).testTag("myCampsitesList"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(viewModel.campsites, key = { it.id }) { campsite ->
                    OwnerCampsiteRow(
                        campsite = campsite,
                        onClick = { navController.navigate("campsite_form/${campsite.id}") },
                        onViewDetails = { navController.navigate("campsite_detail/${campsite.id}") },
                        onViewSchedule = { navController.navigate("owner_schedule/${campsite.id}") },
                        onManageLottery = { navController.navigate("manage_lottery/${campsite.id}") },
                        onReservations = { navController.navigate("owner_reservations/${campsite.id}") },
                    )
                }
                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }
    }
}

/**
 * One campsite card: a small photo, its name, place and price, and the owner's buttons under it.
 * Tapping the card itself runs [onClick].
 *
 * @param campsite the campsite shown on the card
 * @param onClick opens the campsite to view or edit it
 * @param onViewDetails opens its details page with the QR code (US 02.02.01)
 * @param onViewSchedule opens its bookings and reservations
 * @param onManageLottery opens its lottery, to set the winners and draw them (US 02.05.01)
 * @param onReservations opens its guests, to message one of them (US 02.12.01)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OwnerCampsiteRow(
    campsite: Campsite,
    onClick: () -> Unit,
    onViewDetails: () -> Unit,
    onViewSchedule: () -> Unit,
    onManageLottery: () -> Unit,
    onReservations: () -> Unit,
) {
    InfoCard(modifier = Modifier.testTag("myCampsiteItem"), onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CampsitePhoto(
                image = campsite.image,
                modifier = Modifier.size(56.dp).clip(MaterialTheme.shapes.small),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    campsite.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    campsite.location,
                    style = MaterialTheme.typography.bodySmall,
                    color = CampsiteTheme.colors.muted,
                )
                Text(
                    "Up to ${campsite.maxOccupancy} guests · ${formatPrice(campsite.pricePerNight)}/night",
                    style = MaterialTheme.typography.bodySmall,
                    color = CampsiteTheme.colors.muted,
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Button(
                onClick = onManageLottery,
                modifier = Modifier.testTag("manageLotteryButton_${campsite.id}"),
            ) {
                Text("Manage Lottery")
            }
            OutlinedButton(
                onClick = onViewSchedule,
                modifier = Modifier.testTag("viewScheduleButton"),
            ) {
                Text("Bookings & Reservations")
            }
            OutlinedButton(
                onClick = onViewDetails,
                modifier = Modifier.testTag("viewCampsiteDetailsButton_${campsite.id}"),
            ) {
                Text("Details & QR Code")
            }
            OutlinedButton(
                onClick = onReservations,
                modifier = Modifier.testTag("viewReservationsButton"),
            ) {
                Icon(painter = painterResource(R.drawable.ic_message), contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Message Guests", modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}
