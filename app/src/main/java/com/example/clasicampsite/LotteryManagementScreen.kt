/**
 * Purpose: Lets a campsite owner update their lottery listing, set the number of winners and
 * optional waitlist capacity, view the waitlist, and draw/notify entrants
 * (US 02.04.05, US 02.04.06, US 02.04.07, US 02.09.01, #5).
 * Drawing saves the winners in a lottery so they can pick their dates (US 02.05.01).
 * The owner can set the registration period: a first day to join (US 02.04.03) and a last day
 * to join; once that passes, the lottery is drawn automatically the next time someone opens the
 * campsite (US 02.05.01).
 * The whole screen scrolls, so the waitlist is still reachable on small phones. It also links to
 * Notify Waitlist (US 02.10.01).
 * Outstanding issues: The automatic draw waits until someone opens the campsite. Registration
 * dates are picked on a calendar popup, but can't be cleared once saved.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - ChatGPT (OpenAI), 2026-11-06: "Provide a layout for my lotterymanagementscreen"
 *   (AI_Usage.md ChatGPT #5)
 * - ChatGPT (OpenAI), 2026-11-28: Asked ChatGPT to help owners update their campsite lottery
 *   listing and optionally set a maximum waitlist capacity, including help with tests (AI_Usage.md
 *   ChatGPT #2)
 * - Claude (Anthropic), 2026-11-29: "Fix the failing instrumented tests" (AI_Usage.md Claude #27)
 * - Claude (Anthropic), 2026-11-30: Manage Lottery redesign (AI_Usage.md Claude #34)
 * - Claude (Anthropic), 2026-11-30: Alerts: Mark all read and Decline (AI_Usage.md Claude #35)
 * - Gemini (Google), 2026-11-30: "I want to add notifications when campsite is won or lost (#5),
 *   owner booked dates (#25), and owner past/active/cancelled reservations (#26)" (AI_Usage.md
 *   Gemini)
 */
package com.example.clasicampsite

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.Campsite
import com.example.clasicampsite.model.Lottery
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.InitialsAvatar
import com.example.clasicampsite.ui.components.PillTone
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.components.StatusPill
import com.example.clasicampsite.ui.theme.CampsiteTheme
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Screen where a campsite owner manages lottery winner count, draws winners and notifies entrants.
 *
 * @param navController used to go back
 * @param campsiteId the Firestore ID of the campsite whose lottery is managed
 * @param dbController where the campsite, entrants and lottery are loaded from and saved
 **/
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LotteryManagementScreen(
    navController: NavController,
    campsiteId: String,
    dbController: DatabaseController = remember { DatabaseController() }) {
    var campsiteName by remember { mutableStateOf("") }
    var winnerCount by remember { mutableStateOf("") }
    /** last day to join, typed like 2027-05-01 */
    var deadlineText by remember { mutableStateOf("") }
    /** first day to join, typed like 2027-04-01 (US 02.04.03) */
    var opensText by remember { mutableStateOf("") }
    var capacityText by remember { mutableStateOf("") }
    var capacityMessage by remember { mutableStateOf("") }
    var entrantNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var entrantCount by remember { mutableStateOf(0) }

    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    /** errorMessage is only for when the screen can't load, actionError is for a button that failed */
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf("") }
    var campsite by remember { mutableStateOf<Campsite?>(null) }
    var drawnLottery by remember { mutableStateOf<Lottery?>(null) }

    val coroutineScope = rememberCoroutineScope()

    var isSendingNotifications by remember { mutableStateOf(false) }

    /** Load the campsite and its lottery entrants. */
    LaunchedEffect(campsiteId) {
        try {
            isLoading = true
            errorMessage = null

            val loaded = dbController.getCampsite(campsiteId)

            if (loaded == null) {
                errorMessage = "Campsite not found."
            } else {
                campsite = loaded
                campsiteName = loaded.name
                winnerCount = loaded.numberOfWinners.toString()
                deadlineText = loaded.lotteryDeadline?.toString() ?: ""
                opensText = loaded.lotteryOpens?.toString() ?: ""
                capacityText = loaded.lotteryCapacity?.toString() ?: ""
                drawnLottery = dbController.getLottery(campsiteId)

                val entrants = dbController.getLotteryEntrants(campsiteId)
                entrantCount = entrants.size

                entrantNames = entrants.map { entrant ->
                    val user = dbController.getUser(entrant.userId)
                    user.name.ifBlank { "Unnamed user" }
                }
            }
        } catch (e: Exception) {
            errorMessage = "Failed to load lottery information: ${e.localizedMessage}"
        } finally {
            isLoading = false
        }
    }

    /** which card the last success or error message belongs to, so it shows next to that card */
    var messageSection by remember { mutableStateOf("") }

    /** Saves the number of winners (US 02.04.05). */
    fun saveWinners() {
        messageSection = "winners"
        val count = winnerCount.toIntOrNull()

        if (count == null || count <= 0) {
            actionError = "Please enter a number of winners greater than zero."
        } else {
            coroutineScope.launch {
                try {
                    isSaving = true
                    actionError = null
                    successMessage = ""

                    dbController.updateNumberOfWinners(campsiteId, count)

                    successMessage = "Number of winners successfully updated!"
                } catch (e: Exception) {
                    actionError = "Failed to update lottery settings: ${e.localizedMessage}"
                } finally {
                    isSaving = false
                }
            }
        }
    }

    /** Saves the optional waitlist capacity, or removes it when the box is empty (US 02.04.07). */
    fun saveCapacity() {
        val capacity = if (capacityText.isBlank()) null else capacityText.toIntOrNull()

        if (capacityText.isNotBlank() && (capacity == null || capacity <= 0)) {
            capacityMessage = "Enter a capacity greater than zero, or leave it blank."
        } else {
            coroutineScope.launch {
                try {
                    isSaving = true
                    capacityMessage = ""
                    actionError = null
                    dbController.updateLotteryCapacity(campsiteId, capacity)
                    campsite = campsite?.copy(lotteryCapacity = capacity)
                    capacityMessage = if (capacity == null) {
                        "Waitlist capacity removed; unlimited entrants allowed."
                    } else {
                        "Waitlist capacity updated to $capacity."
                    }
                } catch (e: Exception) {
                    capacityMessage = e.localizedMessage
                        ?: "Failed to update waitlist capacity."
                } finally {
                    isSaving = false
                }
            }
        }
    }

    /**
     * Saves the registration period: the first day to join (US 02.04.03) and/or the last day to
     * join, after which the lottery draws itself (US 02.05.01). Either one can be left blank.
     */
    fun savePeriod() {
        messageSection = "period"
        val opens = runCatching { LocalDate.parse(opensText) }.getOrNull()
        val deadline = runCatching { LocalDate.parse(deadlineText) }.getOrNull()
        when {
            opensText.isNotBlank() && opens == null -> actionError = "Enter the opening day like 2027-04-01."
            deadlineText.isNotBlank() && deadline == null -> actionError = "Enter the closing day like 2027-05-01."
            opens == null && deadline == null -> actionError = "Enter an opening day, a closing day, or both."
            opens != null && deadline != null && opens.isAfter(deadline) ->
                actionError = "The opening day must be on or before the closing day."
            else -> coroutineScope.launch {
                try {
                    isSaving = true
                    actionError = null
                    if (opens != null) {
                        dbController.updateLotteryOpens(campsiteId, opens)
                        campsite = campsite?.copy(lotteryOpens = opens)
                    }
                    if (deadline != null) {
                        dbController.updateLotteryDeadline(campsiteId, deadline)
                        campsite = campsite?.copy(lotteryDeadline = deadline)
                    }
                    successMessage = when {
                        opens != null && deadline != null -> "Lottery is open from $opens to $deadline."
                        opens != null -> "Lottery opens on $opens."
                        else -> "Lottery closes after $deadline."
                    }
                } catch (e: Exception) {
                    actionError = "Failed to save the registration period: ${e.localizedMessage}"
                } finally {
                    isSaving = false
                }
            }
        }
    }

    /** Draws the winners now, saves them so they can pick dates, and tells every entrant (#5). */
    fun drawWinners() {
        messageSection = "draw"
        val count = winnerCount.toIntOrNull()
        val site = campsite
        val today = LocalDate.now()
        if (count == null || count <= 0) {
            actionError = "Please enter a number of winners greater than zero."
        } else if (site == null) {
            actionError = "Campsite not found."
        } else if (Lottery.datesBetween(site.availableFrom, site.availableTo, today).isEmpty()) {
            actionError = "Set this campsite's available dates first, so winners have nights to book."
        } else {
            coroutineScope.launch {
                try {
                    isSendingNotifications = true
                    actionError = null
                    successMessage = ""

                    val entrants = dbController.getLotteryEntrants(campsiteId)
                    val entrantIds = entrants.map { it.userId }.distinct()
                    val pickedWinners = Lottery.pickWinners(entrantIds, count)

                    if (pickedWinners.isEmpty()) {
                        actionError = "Nobody has joined this lottery yet."
                    } else {
                        /** save the winners first, so they can book even if a notification fails */
                        val lottery = Lottery.forCampsite(site, pickedWinners, today)
                        dbController.saveLottery(lottery)
                        dbController.markLotteryResolved(campsiteId, pickedWinners)
                        drawnLottery = lottery

                        val skipped = dbController.sendLotteryOutcomeNotifications(
                            campsiteName = campsiteName.ifBlank { "this campsite" },
                            entrantUserIds = entrantIds,
                            winnerUserIds = pickedWinners,
                            lotteryId = lottery.id,
                            campsiteId = campsiteId,
                        )

                        successMessage = "Drew ${pickedWinners.size} winner(s), ${entrantIds.size - pickedWinners.size} not selected." +
                            if (skipped > 0) " $skipped entrant(s) have notifications off." else ""
                    }
                } catch (e: Exception) {
                    actionError = "Failed to draw winners: ${e.localizedMessage}"
                } finally {
                    isSendingNotifications = false
                }
            }
        }
    }

    /** The green or red line under a card, if its last action left a message. */
    @Composable
    fun SectionMessage(section: String) {
        if (messageSection != section) return
        if (successMessage.isNotBlank()) {
            Text(
                text = successMessage,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("lotterySuccessMessage"),
            )
        }
        actionError?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("lotteryActionError"),
            )
        }
    }

    /** the whole screen scrolls together, so the waitlist is still reachable on small phones */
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
            title = "Manage Lottery",
            subtitle = campsiteName.ifBlank { null },
            onBack = { navController.popBackStack() },
        )

        if (isLoading) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Text("Loading lottery information...", color = CampsiteTheme.colors.muted)
            }
            return@Column
        }
        if (errorMessage != null) {
            InfoCard { Text(text = errorMessage ?: "", color = MaterialTheme.colorScheme.error) }
            return@Column
        }

        val alreadyDrawn = drawnLottery?.hasBeenDrawn() == true
        val today = LocalDate.now()
        val site = campsite
        val opensOn = site?.lotteryOpens

        /** where the lottery is up to, at a glance */
        when {
            alreadyDrawn -> StatusPill("Drawn · ${drawnLottery?.winners?.size ?: 0} winner(s)", tone = PillTone.Neutral)
            site != null && site.isLotteryOpen(today) -> StatusPill("Open for entries", tone = PillTone.Primary)
            opensOn != null && today.isBefore(opensOn) -> StatusPill("Opens $opensOn", tone = PillTone.Highlight)
            else -> StatusPill("Registration closed", tone = PillTone.Danger)
        }

        /** the three settings, one short row each */
        InfoCard {
            /** US 02.04.05 */
            SettingRow(label = "Maximum winners") {
                CompactField(
                    value = winnerCount,
                    onValueChange = {
                        winnerCount = it.filter(Char::isDigit)
                        successMessage = ""
                        actionError = null
                    },
                    placeholder = "1",
                    tag = "winnerCountField",
                    number = true,
                    modifier = Modifier.width(84.dp),
                )
                SaveButton(enabled = !isSaving, tag = "saveWinnerCountButton") { saveWinners() }
            }
            SectionMessage("winners")

            HorizontalDivider(color = CampsiteTheme.colors.line)

            /** US 02.04.07: optional, blank means no limit */
            SettingRow(label = "Maximum entrants", hint = "Leave blank for no limit") {
                CompactField(
                    value = capacityText,
                    onValueChange = {
                        capacityText = it.filter(Char::isDigit)
                        capacityMessage = ""
                        actionError = null
                    },
                    placeholder = "∞",
                    tag = "lotteryCapacityField",
                    number = true,
                    modifier = Modifier.width(84.dp),
                )
                SaveButton(enabled = !isSaving, tag = "saveLotteryCapacityButton") { saveCapacity() }
            }
            if (capacityMessage.isNotBlank()) {
                Text(
                    text = capacityMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (capacityMessage.startsWith("Waitlist capacity")) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    modifier = Modifier.testTag("lotteryCapacityMessage"),
                )
            }

            HorizontalDivider(color = CampsiteTheme.colors.line)

            /** US 02.04.03, US 02.05.01: after the closing day, the lottery draws itself */
            SettingRow(label = "Registration period", hint = "When campers can join") {
                SaveButton(enabled = !isSaving, tag = "saveRegistrationPeriodButton") { savePeriod() }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PeriodDateButton(
                    label = "Opens",
                    date = runCatching { LocalDate.parse(opensText) }.getOrNull(),
                    tag = "opensField",
                    modifier = Modifier.weight(1f),
                ) {
                    opensText = it.toString()
                    successMessage = ""
                    actionError = null
                }
                PeriodDateButton(
                    label = "Closes",
                    date = runCatching { LocalDate.parse(deadlineText) }.getOrNull(),
                    tag = "deadlineField",
                    modifier = Modifier.weight(1f),
                ) {
                    deadlineText = it.toString()
                    successMessage = ""
                    actionError = null
                }
            }
            SectionMessage("period")
        }

        /** #5: draw now and tell everyone, or (US 02.10.01) just message the waitlist */
        if (alreadyDrawn) {
            Text(
                text = "${drawnLottery?.winners?.size ?: 0} winner(s) can now pick their dates.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("drawnText"),
            )
        }
        Button(
            enabled = !isSaving && !isSendingNotifications && !alreadyDrawn,
            onClick = { drawWinners() },
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("notifyEntrantsButton"),
        ) {
            Text(
                when {
                    isSendingNotifications -> "Drawing..."
                    alreadyDrawn -> "Winners already drawn"
                    else -> "Draw & Notify Entrants"
                }
            )
        }
        OutlinedButton(
            onClick = { navController.navigate("notify_waitlist/$campsiteId") },
            modifier = Modifier.fillMaxWidth().testTag("lotteryNotifyWaitlistButton"),
        ) {
            Text("Message the waitlist")
        }
        SectionMessage("draw")

        /** US 02.09.01: everyone who has joined, as small name chips */
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = "Lottery Waitlist", style = MaterialTheme.typography.titleMedium)
            Text(text = "$entrantCount entrants", style = MaterialTheme.typography.bodySmall, color = CampsiteTheme.colors.muted)
            Spacer(modifier = Modifier.weight(1f))
            Text(
                "Capacity: ${campsite?.lotteryCapacity?.toString() ?: "Unlimited"}",
                style = MaterialTheme.typography.bodySmall,
                color = CampsiteTheme.colors.muted,
            )
        }

        if (entrantNames.isEmpty()) {
            Text(
                text = "There are currently no entrants on the waitlist.",
                style = MaterialTheme.typography.bodyMedium,
                color = CampsiteTheme.colors.muted,
                modifier = Modifier.testTag("emptyWaitlistMessage"),
            )
        } else {
            FlowRow(
                modifier = Modifier.fillMaxWidth().testTag("lotteryEntrantList"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                entrantNames.forEachIndexed { index, name ->
                    EntrantChip(name = name, modifier = Modifier.testTag("entrant_${index}"))
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * One setting on a single line: its name (and an optional hint) on the left, and its box and
 * Save button on the right.
 *
 * @param label the setting's name
 * @param hint a short grey note under the name, or null for none
 * @param controls the box and button
 */
@Composable
private fun SettingRow(label: String, hint: String? = null, controls: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (hint != null) {
                Text(hint, style = MaterialTheme.typography.bodySmall, color = CampsiteTheme.colors.muted)
            }
        }
        controls()
    }
}

/**
 * A small rounded, pale-pink text box.
 *
 * @param value what is typed
 * @param onValueChange called with the new text
 * @param placeholder grey example shown while the box is empty
 * @param tag test tag for the box
 * @param modifier its width
 * @param label a small label inside the box, or null for none
 * @param number true to show the number keyboard
 */
@Composable
private fun CompactField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    tag: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    number: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = label?.let { { Text(it) } },
        placeholder = { Text(placeholder, color = CampsiteTheme.colors.muted.copy(alpha = 0.7f)) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.background,
            focusedContainerColor = MaterialTheme.colorScheme.background,
            unfocusedBorderColor = CampsiteTheme.colors.line,
        ),
        modifier = modifier.testTag(tag),
    )
}

/**
 * A pale-pink date button with a calendar icon. Tapping it opens a calendar popup to pick the
 * date, like the date buttons on the campsite form.
 *
 * @param label "Opens" or "Closes"
 * @param date the picked date, or null if none yet
 * @param tag test tag for the button
 * @param modifier its width, such as a weight in a row
 * @param onPicked called with the date the owner picks
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodDateButton(
    label: String,
    date: LocalDate?,
    tag: String,
    modifier: Modifier = Modifier,
    onPicked: (LocalDate) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = { showPicker = true },
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ),
        border = BorderStroke(1.dp, CampsiteTheme.colors.line),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = modifier.height(56.dp).testTag(tag),
    ) {
        Icon(painterResource(R.drawable.ic_calendar), contentDescription = null, modifier = Modifier.size(16.dp))
        Column(modifier = Modifier.padding(start = 8.dp).weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = CampsiteTheme.colors.muted)
            Text(date?.toString() ?: "Pick a date", style = MaterialTheme.typography.bodyMedium)
        }
    }

    if (showPicker) {
        /** the calendar works in UTC midnight, so convert both ways in UTC to avoid an off-by-one day */
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onPicked(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                        showPicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

/**
 * The small Save button at the end of a setting row.
 *
 * @param enabled false while something is being saved
 * @param tag test tag for the button
 * @param onClick saves the setting
 */
@Composable
private fun SaveButton(enabled: Boolean, tag: String, onClick: () -> Unit) {
    FilledTonalButton(
        enabled = enabled,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp),
        modifier = Modifier.height(40.dp).testTag(tag),
    ) {
        Text("Save")
    }
}

/**
 * One person on the waitlist: a small pill with their initials and name.
 *
 * @param name the entrant's name
 * @param modifier extra modifiers such as a testTag
 */
@Composable
private fun EntrantChip(name: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, CampsiteTheme.colors.line),
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InitialsAvatar(name = name, size = 28.dp)
            Text(text = name, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
