/**
 * Purpose: Lets a campsite owner select multiple campsites and list them together in a shared
 * lottery: their own (US 02.04.02) and other owners' campsites (US 02.04.08). Other owners are
 * notified when their campsite is added.
 * Outstanding issues: Dates are typed as text (yyyy-MM-dd) instead of picked on a calendar.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-29: "Finish the remaining user stories: admin
 *   ratings/reviews/photos, shared lotteries with other owners, campsite rules, map and calendar"
 *   (AI_Usage.md Claude #26)
 * - Claude (Anthropic), 2026-11-30: restyled to match the app's design
 *   (AI_Usage.md Claude #37)
 */
package com.example.clasicampsite

import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.Campsite
import com.example.clasicampsite.model.Lottery
import com.example.clasicampsite.ui.components.BottomActionBar
import com.example.clasicampsite.ui.components.CampsitePhoto
import com.example.clasicampsite.ui.components.CapsLabel
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.PillTone
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.components.StatusPill
import com.example.clasicampsite.ui.theme.CampsiteTheme
import kotlinx.coroutines.launch
import java.time.LocalDate


/**
 * Screen where a campsite owner creates a shared lottery across multiple campsites.
 *
 * @param navController Navigation controller used to return to the previous screen
 * @param dbController Firestore helper for loading campsites and saving the lottery
 * @param ownerIdOverride Optional owner ID override for testing
 */
@Composable
fun SharedLotteryScreen(
    navController: NavController,
    dbController: DatabaseController = remember { DatabaseController() },
    ownerIdOverride: String? = null,
) {
    val context = LocalContext.current
    val ownerId = remember(ownerIdOverride) {
        ownerIdOverride ?: Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
    }
    val coroutineScope = rememberCoroutineScope()

    var ownedCampsites by remember { mutableStateOf<List<Campsite>>(emptyList()) }
    /** campsites registered by other owners, which can join a shared lottery too (US 02.04.08) */
    var otherCampsites by remember { mutableStateOf<List<Campsite>>(emptyList()) }
    var selectedIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var lotteryTitle by remember { mutableStateOf("") }
    var availableDatesText by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf("") }
    var existingLotteries by remember { mutableStateOf<List<Lottery>>(emptyList()) }
    var drawingLotteryId by remember { mutableStateOf<String?>(null) }

    /** Load all campsites belonging to this owner so they can pick which ones share the lottery. */
    LaunchedEffect(ownerId) {
        try {
            isLoading = true
            errorMessage = null
            ownedCampsites = dbController.getCampsitesByOwner(ownerId)
                .sortedBy { it.name.lowercase() }
            existingLotteries = dbController.getSharedLotteriesForCampsites(ownedCampsites.map { it.id })
            otherCampsites = runCatching { dbController.getCampsites() }.getOrDefault(emptyList())
                .filter { it.ownerId.isNotBlank() && it.ownerId != ownerId }
                .sortedBy { it.name.lowercase() }
        } catch (e: Exception) {
            errorMessage = "Failed to load your campsites: ${e.localizedMessage}"
        } finally {
            isLoading = false
        }
    }

    val canCreate = !isLoading && ownedCampsites.isNotEmpty() && ownedCampsites.size + otherCampsites.size >= 2

    /** Checks the form, then saves the shared lottery and tells the other owners (US 02.04.02, US 02.04.08). */
    fun create() {
        val parsedDates = availableDatesText.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val invalidDate = parsedDates.firstOrNull { runCatching { LocalDate.parse(it) }.isFailure }

        val selectionProblem = Lottery.sharedLotteryProblem(selectedIds, ownedCampsites.map { it.id })

        when {
            lotteryTitle.isBlank() -> errorMessage = "Please enter a title for the shared lottery."
            selectionProblem != null -> errorMessage = selectionProblem
            parsedDates.isEmpty() -> errorMessage = "Please enter at least one valid date."
            invalidDate != null -> errorMessage = "Invalid date format: $invalidDate (use yyyy-MM-dd)."
            else -> {
                coroutineScope.launch {
                    try {
                        isSaving = true
                        errorMessage = null
                        val newLottery = Lottery(
                            title = lotteryTitle.trim(),
                            campsiteIds = selectedIds,
                            availableDates = parsedDates.distinct().sorted(),
                        )
                        dbController.createSharedLottery(newLottery)
                        existingLotteries = dbController.getSharedLotteriesForCampsites(
                            ownedCampsites.map { it.id }
                        )
                        /** a failed notice shouldn't undo the lottery, so it has its own try */
                        val notified = runCatching {
                            dbController.notifyOwnersOfSharedLottery(newLottery, ownerId)
                        }.getOrDefault(0)
                        successMessage = "Shared lottery created for ${selectedIds.size} campsites!" +
                            if (notified > 0) " $notified other owner(s) were notified." else ""
                    } catch (e: Exception) {
                        errorMessage = "Failed to create shared lottery: ${e.localizedMessage}"
                    } finally {
                        isSaving = false
                    }
                }
            }
        }
    }

    /** Draws winners for one of this owner's shared lotteries and tells them (US 02.04.08). */
    fun draw(lottery: Lottery) {
        coroutineScope.launch {
            try {
                drawingLotteryId = lottery.id
                errorMessage = null
                val winners = dbController.drawSharedLotteryWinners(
                    lottery = lottery,
                    winnerCount = lottery.campsiteIds.size,
                )
                existingLotteries = existingLotteries.map {
                    if (it.id == lottery.id) it.copy(winners = winners) else it
                }
                successMessage = if (winners.isEmpty()) {
                    "No entrants have joined any campsite in ${lottery.title} yet."
                } else {
                    "Drew ${winners.size} winner(s) for ${lottery.title}!"
                }
            } catch (e: Exception) {
                errorMessage = "Failed to draw winners: ${e.localizedMessage}"
            } finally {
                drawingLotteryId = null
            }
        }
    }

    /** Picks or un-picks a campsite for the new shared lottery. */
    fun toggle(site: Campsite) {
        selectedIds = if (site.id in selectedIds) selectedIds - site.id else selectedIds + site.id
        errorMessage = null
        successMessage = ""
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ScreenHeader(
                title = "Create Shared Lottery",
                subtitle = "List campsites together in one lottery",
                onBack = { navController.popBackStack() },
                titleTag = "sharedLotteryTitle",
            )

            when {
                isLoading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Loading your campsites...", color = CampsiteTheme.colors.muted)
                }
                !canCreate -> InfoCard {
                    Text(
                        text = "You need a registered campsite, and at least 2 campsites in the app, to create a shared lottery.",
                        color = CampsiteTheme.colors.muted,
                        modifier = Modifier.testTag("notEnoughCampsitesText"),
                    )
                    errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f).testTag("sharedLotteryCampsiteList"),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        InfoCard {
                            CapsLabel("Lottery details")
                            SharedLotteryField(
                                value = lotteryTitle,
                                onValueChange = {
                                    lotteryTitle = it
                                    errorMessage = null
                                    successMessage = ""
                                },
                                label = "Title",
                                placeholder = "Jasper long weekend",
                                tag = "sharedLotteryTitleField",
                            )
                            SharedLotteryField(
                                value = availableDatesText,
                                onValueChange = {
                                    availableDatesText = it
                                    errorMessage = null
                                    successMessage = ""
                                },
                                label = "Nights winners can book",
                                placeholder = "2027-07-10, 2027-07-11",
                                tag = "sharedLotteryDatesField",
                            )
                            Text(
                                "Dates as yyyy-MM-dd, separated by commas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CampsiteTheme.colors.muted,
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CapsLabel("Your campsites", modifier = Modifier.weight(1f))
                            StatusPill("${selectedIds.size} selected", tone = if (selectedIds.size >= 2) PillTone.Primary else PillTone.Neutral)
                        }
                    }
                    items(ownedCampsites, key = { "own_" + it.id }) { site ->
                        SharedSiteRow(site = site, checked = site.id in selectedIds, isOthers = false) { toggle(site) }
                    }

                    if (otherCampsites.isNotEmpty()) {
                        item {
                            Column(modifier = Modifier.padding(top = 6.dp)) {
                                CapsLabel("Other owners' campsites", modifier = Modifier.testTag("otherOwnersHeader"))
                                Text(
                                    "Their owner gets a notification when you add their campsite.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CampsiteTheme.colors.muted,
                                )
                            }
                        }
                        items(otherCampsites, key = { "other_" + it.id }) { site ->
                            SharedSiteRow(site = site, checked = site.id in selectedIds, isOthers = true) { toggle(site) }
                        }
                    }

                    if (existingLotteries.isNotEmpty()) {
                        item { CapsLabel("Your shared lotteries", modifier = Modifier.padding(top = 6.dp)) }
                        items(existingLotteries, key = { "lottery_" + it.id }) { lottery ->
                            SharedLotteryCard(
                                lottery = lottery,
                                isDrawing = drawingLotteryId == lottery.id,
                                canDraw = drawingLotteryId == null,
                                onDraw = { draw(lottery) },
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(8.dp)) }
                }
            }
        }

        if (canCreate) {
            /** messages sit just above the bottom bar, so they are always on screen */
            errorMessage?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp).testTag("sharedLotteryError"),
                )
            }
            if (successMessage.isNotBlank()) {
                Text(
                    text = successMessage,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp).testTag("sharedLotterySuccess"),
                )
            }
            BottomActionBar {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (selectedIds.size == 1) "1 campsite" else "${selectedIds.size} campsites",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text("Pick 2 or more", style = MaterialTheme.typography.bodySmall, color = CampsiteTheme.colors.muted)
                }
                Button(
                    enabled = !isSaving,
                    onClick = { create() },
                    modifier = Modifier.height(52.dp).testTag("createSharedLotteryButton"),
                ) {
                    Text(if (isSaving) "Creating..." else "Create lottery ›")
                }
            }
        }
    }
}

/**
 * A rounded, pale-pink text box with its label above it, like the ones on the Profile screen.
 *
 * @param value what is typed
 * @param onValueChange called with the new text
 * @param label shown above the box
 * @param placeholder grey example shown while the box is empty
 * @param tag test tag for the box
 */
@Composable
private fun SharedLotteryField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    tag: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = CampsiteTheme.colors.muted)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = CampsiteTheme.colors.muted.copy(alpha = 0.7f)) },
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.background,
                focusedContainerColor = MaterialTheme.colorScheme.background,
                unfocusedBorderColor = CampsiteTheme.colors.line,
            ),
            modifier = Modifier.fillMaxWidth().testTag(tag),
        )
    }
}

/**
 * One campsite to pick, with its photo (or cartoon scene), name and place. A picked campsite gets a
 * teal border and a ticked box, like the campsite picker on Pick your nights.
 *
 * @param site the campsite
 * @param checked true if it is picked
 * @param isOthers true if another owner registered it
 * @param onClick picks or un-picks it
 */
@Composable
private fun SharedSiteRow(site: Campsite, checked: Boolean, isOthers: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag("sharedSite_${site.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            if (checked) 2.dp else 1.dp,
            if (checked) MaterialTheme.colorScheme.primary else CampsiteTheme.colors.line,
        ),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CampsitePhoto(
                image = site.image,
                sceneKey = site.id,
                modifier = Modifier.size(52.dp).clip(MaterialTheme.shapes.medium),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(site.name.ifBlank { "(no name)" }, style = MaterialTheme.typography.titleSmall)
                Text(site.location, style = MaterialTheme.typography.bodySmall, color = CampsiteTheme.colors.muted)
                if (isOthers) {
                    Text(
                        "Another owner · they'll be notified",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Checkbox(checked = checked, onCheckedChange = null)
        }
    }
}

/**
 * One of this owner's shared lotteries: its title, how many campsites, whether it's been drawn, and
 * a button to draw it.
 *
 * @param lottery the shared lottery
 * @param isDrawing true while this lottery is being drawn
 * @param canDraw false while any lottery is being drawn
 * @param onDraw draws its winners
 */
@Composable
private fun SharedLotteryCard(lottery: Lottery, isDrawing: Boolean, canDraw: Boolean, onDraw: () -> Unit) {
    InfoCard(modifier = Modifier.testTag("sharedLotteryItem_${lottery.id}")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(lottery.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (lottery.winners.isNotEmpty()) {
                StatusPill("Drawn", tone = PillTone.Neutral)
            } else {
                StatusPill("Open", tone = PillTone.Primary)
            }
        }
        Text(
            "${lottery.campsiteIds.size} campsites · ${lottery.winners.size} winner(s) drawn",
            style = MaterialTheme.typography.bodySmall,
            color = CampsiteTheme.colors.muted,
        )
        OutlinedButton(
            enabled = canDraw,
            onClick = onDraw,
            modifier = Modifier.padding(top = 4.dp).testTag("drawSharedLottery_${lottery.id}"),
        ) {
            Text(if (isDrawing) "Drawing..." else "Draw & Notify Winners")
        }
    }
}
