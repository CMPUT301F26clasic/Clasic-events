/**
 * Purpose: The admin screen that lists every campsite. Tapping one opens its details,
 * and admins can remove campsites that violate policy after confirming (US 03.01.01).
 * Removing one also removes its waitlist, ratings, reviews, reservations and lottery.
 * Only admins can use it; everyone else sees "Admins only" (US 03.11.01). Campsites use the
 * same photo cards as the Browse screen.
 * Outstanding issues: None.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-29: Cartoon campsite pictures (AI_Usage.md Claude #29)
 */
package com.example.clasicampsite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.clasicampsite.model.Campsite
import com.example.clasicampsite.ui.components.CampsiteCard
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.theme.CampsiteTheme

/**
 * The admin's list of every campsite, each as a photo card with a remove button.
 *
 * @param navController used to go back and to open a campsite's details
 */
@Composable
fun AdminCampsitesScreen(navController: NavController) {
    /** only admins can see this screen. null = still checking with Firestore. */
    val context = LocalContext.current
    var allowed by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) {
        allowed = AdminAccess.isAdmin(context)
    }
    if (allowed != true) {
        AdminOnlyMessage(navController, checking = allowed == null)
        return
    }

    val viewModel: AdminCampsitesViewModel = viewModel()
    var campsiteToRemove by remember { mutableStateOf<Campsite?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ScreenHeader(
            title = "All campsites",
            subtitle = "Admin",
            onBack = { navController.popBackStack() },
        )
        if (viewModel.message.isNotBlank()) {
            Text(viewModel.message, style = MaterialTheme.typography.bodyMedium)
        }

        if (!viewModel.loaded) {
            Text("Loading...", color = CampsiteTheme.colors.muted)
        } else if (viewModel.campsites.isEmpty()) {
            Text("No campsites yet.", color = CampsiteTheme.colors.muted)
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f).testTag("adminCampsiteList"),
            ) {
                items(viewModel.campsites, key = { it.id }) { campsite ->
                    CampsiteCard(
                        name = if (campsite.name.isBlank()) "(no name)" else campsite.name,
                        location = campsite.location,
                        rating = campsite.rating,
                        price = campsite.pricePerNight,
                        image = campsite.image,
                        sceneKey = campsite.id,
                        photoHeight = 110.dp,
                        onClick = { navController.navigate("campsite_detail/${campsite.id}") },
                    ) {
                        Text(
                            "Max occupancy: ${campsite.maxOccupancy} · Available ${campsite.availableFrom} to ${campsite.availableTo}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CampsiteTheme.colors.muted,
                        )
                        TextButton(
                            onClick = { campsiteToRemove = campsite },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.testTag("removeCampsiteButton_${campsite.id}"),
                        ) {
                            Text("Remove campsite")
                        }
                    }
                }
            }
        }
    }

    val target = campsiteToRemove
    if (target != null) {
        AlertDialog(
            onDismissRequest = { campsiteToRemove = null },
            title = { Text("Remove campsite?") },
            text = { Text("This deletes \"${target.name.ifBlank { "(no name)" }}\". It can't be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.removeCampsite(target)
                        campsiteToRemove = null
                    },
                    modifier = Modifier.testTag("confirmRemoveCampsiteButton"),
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { campsiteToRemove = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}