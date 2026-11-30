/**
 * Purpose: The Browse tab from the Campsite design: a round search bar (US 01.01.01) with a filter
 * button for location, dates and number of guests (US 01.01.02), quick chips (guests, dates,
 * lottery open, rating 4+ and popular tags) and big photo cards. Tapping a campsite opens its
 * details.
 * Outstanding issues: Loads every campsite at once, which is fine for a class project but slow
 * with many campsites.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic): "Explain the search bar code to me and give me comments" (AI_Usage.md
 *   Claude #5)
 * - Claude (Anthropic), 2026-11-29: Cartoon campsite pictures (AI_Usage.md Claude #29)
 */
package com.example.clasicampsite

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.Campsite
import com.example.clasicampsite.model.CampsiteFilter
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.Instant
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.example.clasicampsite.ui.components.CampsiteCard
import com.example.clasicampsite.ui.components.MainNavBar
import com.example.clasicampsite.ui.components.MainTab
import com.example.clasicampsite.ui.components.PillChip
import com.example.clasicampsite.ui.theme.CampsiteTheme
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Sample campsites the list tests use, so they don't depend on what is saved in Firestore. */
internal val sampleCampsites = listOf(
    Campsite("hello", "Pine Ridge", "Jasper, AB", 6, 3.0, LocalDate.of(2027, 5, 1), LocalDate.of(2027, 9, 30)),
    Campsite("bye", "Lakeside Haven", "Banff, AB", 4, 2.5, LocalDate.of(2027, 6, 1), LocalDate.of(2027, 8, 31)),
    Campsite("what", "Cedar Hollow", "Canmore, AB", 10, 4.4, LocalDate.of(2027, 5, 15), LocalDate.of(2027, 10, 15)),
    Campsite("sorry", "Sunset Meadows", "Kananaskis, AB", 8, 5.0, LocalDate.of(2027, 7, 1), LocalDate.of(2027, 9, 15)),
    Campsite("craycray", "River Bend", "Hinton, AB", 2, 3.8, LocalDate.of(2027, 5, 1), LocalDate.of(2027, 7, 31))
)

/**
 * Checks if this campsite matches the search bar text (US 01.01.01).
 * A number matches campsites that hold at least that many guests.
 *
 * @param query the text typed into the search bar
 * @return true if the name or location contains the text, or the campsite fits that many guests
 */
internal fun Campsite.matchesSearch(query: String): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true

    val matchesText = name.contains(q, ignoreCase = true) ||
            location.contains(q, ignoreCase = true)

    val number = q.toIntOrNull()
    val matchesOccupancy = number != null && maxOccupancy >= number

    return matchesText || matchesOccupancy
}

/**
 * Checks if this campsite passes every filter that is set (US 01.01.02).
 *
 * @param filter the location, guests and dates picked in the filter dialog
 * @return true if the campsite matches all of them
 */
internal fun Campsite.matchesFilter(filter: CampsiteFilter): Boolean {
    if (filter.location.isNotBlank() &&
        !location.contains(filter.location.trim(), ignoreCase = true)
    ) return false

    if (filter.guests != null && maxOccupancy < filter.guests) return false

    /**
     * The campsite must be available for the whole requested stay.
     * If only one date is picked, that single date must be available.
     */
    val needFrom = filter.startDate ?: filter.endDate
    val needTo = filter.endDate ?: filter.startDate
    if (needFrom != null && needTo != null) {
        if (availableFrom.isAfter(needFrom) || availableTo.isBefore(needTo)) return false
    }

    return true
}

/** Key Home uses to tell Browse which chip to start with. */
internal const val BROWSE_CHIP_KEY = "browseChip"

/** The Browse chip for campsites whose lottery is open. */
internal const val BROWSE_CHIP_LOTTERY = "lottery_open"

/**
 * Shows the campsites saved in Firestore with a search bar (US 01.01.01), a filter button and
 * quick filter chips (US 01.01.02). Tapping a campsite opens its details (US 01.01.04).
 *
 * @param navController used to open a campsite's details
 * @param dbController where the campsites are loaded from
 * @param campsites campsites to show instead of loading them, used by the tests
 */
@Composable
fun CampsiteListScreen(
    navController: NavController,
    dbController: DatabaseController = remember { DatabaseController() },
    campsites: List<Campsite>? = null,
) {
    /** a chip picked on Home before opening Browse, if any */
    val startChip = remember {
        navController.previousBackStackEntry?.savedStateHandle?.remove<String>(BROWSE_CHIP_KEY)
    }
    val today = remember { LocalDate.now() }
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(CampsiteFilter()) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var lotteryOpenOnly by remember { mutableStateOf(startChip == BROWSE_CHIP_LOTTERY) }
    var highRatedOnly by remember { mutableStateOf(false) }
    var selectedTag by remember { mutableStateOf(startChip?.takeIf { it != BROWSE_CHIP_LOTTERY }) }
    var allCampsites by remember { mutableStateOf(campsites ?: emptyList()) }
    var isLoading by remember { mutableStateOf(campsites == null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(campsites) {
        if (campsites == null) {
            try {
                allCampsites = dbController.getCampsites().sortedBy { it.name.lowercase() }
            } catch (e: Exception) {
                errorMessage = "Failed to load campsites: ${e.localizedMessage}"
            } finally {
                isLoading = false
            }
        }
    }

    /** the most used campsite tags, shown as extra chips like the design's "Lakeside" */
    val popularTags = remember(allCampsites) {
        allCampsites.flatMap { it.tags }
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .entries.sortedByDescending { it.value }
            .take(5)
            .map { it.key }
    }

    val isOpen: (Campsite) -> Boolean = { it.isLotteryOpen(today) && !it.lotteryResolved }
    val filteredCampsites = remember(allCampsites, searchQuery, filter, selectedTag, lotteryOpenOnly, highRatedOnly) {
        allCampsites.filter {
            it.matchesSearch(searchQuery) && it.matchesFilter(filter) &&
                (selectedTag == null || it.tags.any { tag -> tag.trim().lowercase() == selectedTag }) &&
                (!lotteryOpenOnly || isOpen(it)) &&
                (!highRatedOnly || it.rating >= 4.0)
        }
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Browse campsites",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp).testTag("browseTitle")
            )

            /** the round search bar with the filter button at its end (US 01.01.01, US 01.01.02) */
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search campsites, places…") },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    /** turns solid and shows how many filters are on, e.g. "2" (US 01.01.02) */
                    val activeFilters = filter.activeCount
                    Surface(
                        onClick = { showFilterDialog = true },
                        modifier = Modifier.padding(end = 6.dp).height(38.dp).widthIn(min = 38.dp).testTag("filterButton"),
                        shape = CircleShape,
                        color = if (activeFilters > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                        contentColor = if (activeFilters > 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (activeFilters > 0) 10.dp else 0.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_filter),
                                contentDescription = if (activeFilters > 0) "Filters, $activeFilters on" else "Filters",
                                modifier = Modifier.size(18.dp)
                            )
                            if (activeFilters > 0) {
                                Text(
                                    "$activeFilters",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.testTag("filterCountBadge")
                                )
                            }
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = CampsiteTheme.colors.line
                ),
                modifier = Modifier.fillMaxWidth().testTag("searchField")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    PillChip(
                        label = "Lottery open",
                        selected = lotteryOpenOnly,
                        onClick = { lotteryOpenOnly = !lotteryOpenOnly },
                        modifier = Modifier.testTag("lotteryOpenChip")
                    )
                }
                item {
                    PillChip(
                        label = "Rating 4+",
                        selected = highRatedOnly,
                        onClick = { highRatedOnly = !highRatedOnly },
                        modifier = Modifier.testTag("ratingChip")
                    )
                }
                items(popularTags) { tag ->
                    PillChip(
                        label = tag.replaceFirstChar { it.uppercase() },
                        selected = tag == selectedTag,
                        onClick = { selectedTag = if (tag == selectedTag) null else tag },
                        modifier = Modifier.testTag("tagChip_$tag")
                    )
                }
            }

            if (isLoading) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text("Loading campsites...", color = CampsiteTheme.colors.muted)
                }
            } else if (errorMessage != null) {
                Text(
                    text = errorMessage ?: "",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("errorText")
                )
            } else if (filteredCampsites.isEmpty()) {
                Text(
                    text = "No campsites found",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CampsiteTheme.colors.muted,
                    modifier = Modifier.testTag("noResultsText")
                )
            } else {
                val place = filter.location.trim()
                Text(
                    text = buildString {
                        append(if (filteredCampsites.size == 1) "1 campsite" else "${filteredCampsites.size} campsites")
                        if (place.isNotEmpty()) append(" near $place")
                        filter.guests?.let { append(" · $it+ guests") }
                        val from = filter.startDate
                        val to = filter.endDate
                        when {
                            from != null && to != null -> append(" · ${shortDay(from)} – ${shortDay(to)}")
                            from != null -> append(" · ${shortDay(from)}")
                            to != null -> append(" · ${shortDay(to)}")
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = CampsiteTheme.colors.muted,
                    modifier = Modifier.testTag("resultCountText")
                )
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("campsiteList"),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(filteredCampsites, key = { it.id }) { campsite ->
                        CampsiteCard(
                            name = campsite.name,
                            location = campsite.location,
                            rating = campsite.rating,
                            price = campsite.pricePerNight,
                            image = campsite.image,
                            sceneKey = campsite.id,
                            photoHeight = 140.dp,
                            badge = if (isOpen(campsite)) "Lottery open" else null,
                            details = listOf(campsite.location, "up to ${campsite.maxOccupancy}")
                                .filter { it.isNotBlank() }
                                .joinToString(" · "),
                            onClick = { navController.navigate("campsite_detail/${campsite.id}") }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(8.dp)) }
                }
            }
        }

        MainNavBar(navController = navController, selected = MainTab.Browse)
    }

    if (showFilterDialog) {
        FilterDialog(
            current = filter,
            onApply = {
                filter = it
                showFilterDialog = false
            },
            onDismiss = { showFilterDialog = false }
        )
    }
}

/**
 * Turns a date into a short label like "Dec 4" for the results line under the search bar.
 *
 * @param date the date
 * @return the short label
 */
private fun shortDay(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))

/**
 * Popup for filtering campsites by location, dates and number of guests (US 01.01.02).
 *
 * @param current the filter that is set right now
 * @param onApply called with the new filter when Apply is tapped
 * @param onDismiss called when the popup is closed without applying
 */
@Composable
private fun FilterDialog(
    current: CampsiteFilter,
    onApply: (CampsiteFilter) -> Unit,
    onDismiss: () -> Unit
) {
    var location by remember { mutableStateOf(current.location) }
    var guests by remember { mutableStateOf(current.guests?.toString() ?: "") }
    var startDate by remember { mutableStateOf(current.startDate) }
    var endDate by remember { mutableStateOf(current.endDate) }

    val start = startDate
    val end = endDate
    val dateError = start != null && end != null && end.isBefore(start)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filter campsites") },
        text = {
            Column {
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("filterLocation")
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = guests,
                    onValueChange = { guests = it.filter(Char::isDigit) },
                    label = { Text("Number of guests") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("filterGuests")
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    DateField(
                        label = "Start date",
                        date = startDate,
                        onDateSelected = { startDate = it },
                        modifier = Modifier.weight(1f),
                        tag = "filterStartDate",
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    DateField(
                        label = "End date",
                        date = endDate,
                        onDateSelected = { endDate = it },
                        modifier = Modifier.weight(1f),
                        tag = "filterEndDate",
                    )
                }

                if (dateError) {
                    Text(
                        text = "End date must be after start date",
                        fontSize = 12.sp,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !dateError,
                onClick = {
                    onApply(
                        CampsiteFilter(
                            location = location,
                            guests = guests.toIntOrNull(),
                            startDate = startDate,
                            endDate = endDate
                        )
                    )
                },
                modifier = Modifier.testTag("applyFilterButton")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = { onApply(CampsiteFilter()) },
                    modifier = Modifier.testTag("resetFilterButton")
                ) {
                    Text("Reset")
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

/**
 * Button that opens a date picker for one filter date.
 *
 * @param label text shown on the button when no date is picked
 * @param date the picked date, or null
 * @param onDateSelected called with the new date, or null when it is cleared
 * @param modifier layout modifier for the button
 * @param tag test tag for the button
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(
    label: String,
    date: LocalDate?,
    onDateSelected: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier,
    tag: String
) {
    var showPicker by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = { showPicker = true },
        modifier = modifier.testTag(tag)
    ) {
        Text(date?.toString() ?: label)
    }

    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date
                ?.atStartOfDay(ZoneOffset.UTC)
                ?.toInstant()
                ?.toEpochMilli()
        )

        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onDateSelected(
                            Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        )
                    }
                    showPicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = state)
        }
    }
}