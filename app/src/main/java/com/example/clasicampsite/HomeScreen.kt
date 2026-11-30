/**
 * Purpose: The app's home screen from the Campsite design. It has a bell for notifications, a
 * search bar that opens the campsite list, quick chips (lottery open and popular tags), a card
 * for any lottery the user won and still needs to book, a big featured campsite, a row of popular
 * campsites, hosting shortcuts (My Campsites, Register a campsite), admin moderation shortcuts
 * for admins, and the main bottom bar with the raised QR scan button (US 01.12.01).
 * Outstanding issues: None.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-25: Admin roles and View as (AI_Usage.md Claude #17)
 * - Claude (Anthropic), 2026-11-26: Removing owners and admin images (AI_Usage.md Claude #18)
 * - Claude (Anthropic), 2026-11-29: Cartoon campsite pictures (AI_Usage.md Claude #29)
 * - Claude (Anthropic), 2026-11-30: Alerts: Mark all read and Decline (AI_Usage.md Claude #35)
 */
package com.example.clasicampsite

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.Campsite
import com.example.clasicampsite.model.Lottery
import com.example.clasicampsite.model.Reservation
import com.example.clasicampsite.ui.components.MainNavBar
import com.example.clasicampsite.ui.components.MainTab
import com.example.clasicampsite.ui.components.RoundIconButton
import com.example.clasicampsite.ui.components.SectionHeader
import com.example.clasicampsite.ui.components.SmallCampsiteCard
import com.example.clasicampsite.ui.theme.CampsiteTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.clasicampsite.ui.components.CampsitePhoto
import com.example.clasicampsite.ui.components.PillChip
import com.example.clasicampsite.ui.components.PillTone
import com.example.clasicampsite.ui.components.PriceText
import com.example.clasicampsite.ui.components.RatingText
import com.example.clasicampsite.ui.components.StatusPill
import com.example.clasicampsite.ui.components.amenityIcon
import java.time.LocalDate

/**
 * The main home screen of clasiCampsite. The Browse, Trips and Profile tabs and the bell keep
 * the testTags the old home buttons had, so existing tests still find them.
 *
 * @param navController used to open the other screens
 * @param dbController reads won lotteries and campsites from Firestore
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    navController: NavController,
    dbController: DatabaseController = remember { DatabaseController() }
) {
    /** check whether this device is an admin each time Home is shown (US 03.11.01) */
    val context = LocalContext.current
    val deviceId = AdminAccess.deviceId(context)
    var isAdmin by remember { mutableStateOf(false) }
    var winsToBook by remember { mutableStateOf<List<Lottery>>(emptyList()) }
    /** true if any alert hasn't been marked read yet, to show the dot on the bell */
    var hasUnread by remember { mutableStateOf(false) }
    var popular by remember { mutableStateOf<List<Campsite>>(emptyList()) }
    /** the big campsite near the top: one with an open lottery, or else the best rated */
    var featured by remember { mutableStateOf<Campsite?>(null) }
    /** the most used campsite tags, shown as quick chips under the search bar */
    var topTags by remember { mutableStateOf<List<String>>(emptyList()) }
    val today = remember { LocalDate.now() }
    /** shown under the header if a scanned code isn't a campsite or the scanner can't open */
    var scanError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        isAdmin = AdminAccess.isAdmin(context)
    }
    /**
     * draws any lottery whose last day to join has passed (US 02.05.01), then loads the lotteries
     * this device won and hasn't booked yet (US 01.04.01); a failure just hides that part
     */
    LaunchedEffect(deviceId) {
        val allCampsites = try {
            dbController.getCampsites()
        } catch (e: Exception) {
            emptyList()
        }
        runCatching { dbController.resolveDueLotteries(allCampsites) }
        val byRating = allCampsites.sortedByDescending { it.rating }
        featured = byRating.firstOrNull { it.isLotteryOpen(today) && !it.lotteryResolved } ?: byRating.firstOrNull()
        popular = byRating.filter { it.id != featured?.id }.take(6)
        topTags = allCampsites.flatMap { it.tags }
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .entries.sortedByDescending { it.value }
            .take(4)
            .map { it.key }
        winsToBook = try {
            val reservations = dbController.getReservationsForUser(deviceId)
            dbController.getWonLotteriesForUser(deviceId).filter {
                it.isWinner(deviceId) && !Reservation.hasActiveReservationFor(reservations, it.id)
            }
        } catch (e: Exception) {
            emptyList()
        }
        hasUnread = runCatching { dbController.getNotifications(deviceId).any { it["read"] != true } }
            .getOrDefault(false)
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Find your perfect",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CampsiteTheme.colors.muted
                    )
                    Text(
                        text = "Campsite escape",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                RoundIconButton(
                    icon = R.drawable.ic_bell,
                    contentDescription = "Notifications",
                    onClick = { navController.navigate("notifications") },
                    showDot = winsToBook.isNotEmpty() || hasUnread,
                    modifier = Modifier.testTag("notificationButton")
                )
            }

            scanError?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("scanErrorText")
                )
            }

            /** looks like a search bar; tapping it opens the full campsite list with search and filters */
            Surface(
                onClick = { navController.navigate("campsites") },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("homeSearchBar"),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, CampsiteTheme.colors.line)
            ) {
                Row(
                    modifier = Modifier.padding(start = 18.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = CampsiteTheme.colors.muted,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Search campsites, places…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = CampsiteTheme.colors.muted,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_filter),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            /** quick chips: each opens Browse with that chip already picked */
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    PillChip(
                        label = "Campsites",
                        selected = true,
                        icon = R.drawable.ic_tent,
                        onClick = { navController.navigate("campsites") },
                        modifier = Modifier.testTag("homeChip_all")
                    )
                }
                item {
                    PillChip(
                        label = "Lottery open",
                        selected = false,
                        icon = R.drawable.ic_ticket,
                        onClick = { openBrowseWith(navController, BROWSE_CHIP_LOTTERY) },
                        modifier = Modifier.testTag("homeChip_lottery")
                    )
                }
                items(topTags) { tag ->
                    PillChip(
                        label = tag.replaceFirstChar { it.uppercase() },
                        selected = false,
                        icon = amenityIcon(tag),
                        onClick = { openBrowseWith(navController, tag) },
                        modifier = Modifier.testTag("homeChip_$tag")
                    )
                }
            }

            winsToBook.forEach { lottery ->
                WonLotteryBanner(
                    title = lottery.title,
                    onClick = { navController.navigate("available_dates/${lottery.id}") },
                    modifier = Modifier.testTag("homeLotteryWin_${lottery.id}")
                )
            }

            featured?.let { campsite ->
                FeaturedCampsite(
                    campsite = campsite,
                    lotteryOpen = campsite.isLotteryOpen(today) && !campsite.lotteryResolved,
                    onClick = { navController.navigate("campsite_detail/${campsite.id}") },
                    modifier = Modifier.testTag("featuredCampsite")
                )
            }

            if (popular.isNotEmpty()) {
                SectionHeader(
                    title = "Popular campsites",
                    actionLabel = "View all",
                    onAction = { navController.navigate("campsites") },
                    actionTag = "viewAllCampsitesButton"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(popular, key = { it.id }) { campsite ->
                        SmallCampsiteCard(
                            name = campsite.name,
                            rating = campsite.rating,
                            price = campsite.pricePerNight,
                            image = campsite.image,
                            sceneKey = campsite.id,
                            onClick = { navController.navigate("campsite_detail/${campsite.id}") },
                            modifier = Modifier.testTag("popularCampsite_${campsite.id}")
                        )
                    }
                }
            }

            SectionHeader(title = "Hosting")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HomeTile(
                    label = "My Campsites",
                    icon = R.drawable.ic_tent,
                    onClick = { navController.navigate("my_campsites") },
                    modifier = Modifier.weight(1f).testTag("myCampsitesButton")
                )
                HomeTile(
                    label = "Register a campsite",
                    icon = R.drawable.ic_plus,
                    // Opens the same full register form as My Campsites > Add site (US 02.01.01)
                    onClick = { navController.navigate("campsite_form") },
                    modifier = Modifier.weight(1f).testTag("registerCampsiteButton")
                )
            }

            /** admin buttons only show for admins */
            if (isAdmin) {
                SectionHeader(title = "Admin")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminShortcut("Profiles", "admin_profiles", "adminProfilesButton", navController)
                    AdminShortcut("Campsites", "admin_campsites", "adminCampsitesButton", navController)
                    AdminShortcut("Images", "admin_images", "adminImagesButton", navController)
                    AdminShortcut("Reviews", "admin_reviews", "adminReviewsButton", navController)
                    AdminShortcut("Notification logs", "admin_notifications", "adminNotificationsButton", navController)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        MainNavBar(
            navController = navController,
            selected = MainTab.Home,
            browseTag = "campsiteButton",
            tripsTag = "reservationButton",
            profileTag = "profileButton",
            onScanError = { message -> scanError = message }
        )
    }
}

/**
 * Opens Browse with one chip already picked, by leaving the chip on Home's back stack entry
 * for Browse to read.
 *
 * @param navController used to open Browse
 * @param chip the chip to pick: [BROWSE_CHIP_LOTTERY] or a campsite tag
 */
private fun openBrowseWith(navController: NavController, chip: String) {
    navController.currentBackStackEntry?.savedStateHandle?.set(BROWSE_CHIP_KEY, chip)
    navController.navigate("campsites")
}

/**
 * The big campsite photo near the top of Home, with its name, place, rating and price under it.
 *
 * @param campsite the campsite to show
 * @param lotteryOpen whether to put the pink "Lottery open" pill on the photo
 * @param onClick called when it is tapped
 * @param modifier extra modifiers such as a testTag
 */
@Composable
private fun FeaturedCampsite(campsite: Campsite, lotteryOpen: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box {
                CampsitePhoto(
                    image = campsite.image,
                    sceneKey = campsite.id,
                    contentDescription = "Photo of ${campsite.name}",
                    modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(20.dp))
                )
                if (lotteryOpen) {
                    StatusPill(
                        text = "Lottery open",
                        tone = PillTone.Highlight,
                        modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                    )
                }
            }
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(campsite.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    RatingText(rating = campsite.rating, prefix = if (campsite.location.isNotBlank()) "${campsite.location} ·" else null)
                }
                PriceText(price = campsite.pricePerNight)
            }
        }
    }
}

/**
 * The pink "You won" card that opens date picking for a won lottery (US 01.04.01).
 *
 * @param title the lottery's title
 * @param onClick called when the card is tapped
 * @param modifier extra modifiers such as a testTag
 */
@Composable
private fun WonLotteryBanner(title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val extras = CampsiteTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = extras.highlightSoft
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(38.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(shape = CircleShape, color = extras.highlight, contentColor = extras.onHighlight) {
                    Icon(
                        painter = painterResource(R.drawable.ic_trophy),
                        contentDescription = null,
                        modifier = Modifier.padding(9.dp).size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("You won $title", style = MaterialTheme.typography.titleSmall)
                Text("Pick your nights", style = MaterialTheme.typography.bodySmall, color = extras.onHighlightSoft)
            }
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = extras.onHighlightSoft
            )
        }
    }
}

/**
 * A white square shortcut on Home with an icon and a label.
 *
 * @param label the words on the tile
 * @param icon the drawable icon on the tile
 * @param onClick called when the tile is tapped
 * @param modifier extra modifiers such as weight and a testTag
 */
@Composable
private fun HomeTile(label: String, @DrawableRes icon: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, CampsiteTheme.colors.line)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.padding(9.dp).size(20.dp)
                )
            }
            Text(label, style = MaterialTheme.typography.titleSmall)
        }
    }
}

/**
 * One admin moderation shortcut button (US 03.11.01).
 *
 * @param label the words on the button
 * @param route the screen it opens
 * @param tag the testTag the old home button had
 * @param navController used to open the screen
 */
@Composable
private fun AdminShortcut(label: String, route: String, tag: String, navController: NavController) {
    FilledTonalButton(
        onClick = { navController.navigate(route) },
        modifier = Modifier.testTag(tag)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_shield),
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Text(label, modifier = Modifier.padding(start = 6.dp))
    }
}
