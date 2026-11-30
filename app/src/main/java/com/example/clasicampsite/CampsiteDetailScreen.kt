/**
 * Purpose: The campsite details screen from the Campsite design: a big photo with back and share
 * buttons, a rounded sheet with the name, rating, amenity icons, description, a map tile
 * (US 02.01.02) and the lottery line, and a bottom price bar to join or leave the lottery.
 * Under that, users can give a 1-5 star rating, write a review (US 01.13.02) and message the
 * owner (US 01.14.01), and the owner sees Manage Lottery and the campsite QR code (US 02.02.01).
 * Opening a campsite whose lottery deadline has passed draws its winners (US 02.05.01).
 * Outstanding issues: The automatic draw only happens when someone opens the campsite.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - ChatGPT (OpenAI), 2026-11-28: Asked ChatGPT to help implement campsite QR codes that link to
 *   campsite details, and to integrate the generated QR code into the app (AI_Usage.md ChatGPT #1)
 * - Claude (Anthropic), 2026-11-29: Cartoon campsite pictures (AI_Usage.md Claude #29)
 */
package com.example.clasicampsite

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.Campsite
import com.example.clasicampsite.model.Review
import com.example.clasicampsite.ui.components.BottomActionBar
import com.example.clasicampsite.ui.components.CampsitePhoto
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.InitialsAvatar
import com.example.clasicampsite.ui.components.PriceText
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.components.SectionHeader
import com.example.clasicampsite.ui.components.amenityIcon
import com.example.clasicampsite.ui.theme.CampsiteTheme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Shows details, lottery join/leave controls, a star rating picker, written reviews and a
 * button to message the owner for [campsiteId].
 *
 * @param navController used to go back or open Manage Lottery
 * @param campsiteId the Firestore ID of the campsite, or "" for a built-in sample
 * @param dbController where the campsite, lottery, ratings and reviews are loaded from and saved
 */
@Composable
fun CampsiteDetailScreen(
    navController: NavController,
    campsiteId: String = "",
    dbController: DatabaseController = remember { DatabaseController() }
) {
    var campsite by remember { mutableStateOf<Campsite?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    /** keya adding variables for already in lottery list */
    var alreadyinLottery by remember { mutableStateOf(false) }
    var updateLottery by remember { mutableStateOf(false) }
    /** shown under the join button, so a failed join doesn't hide the campsite */
    var lotteryError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val userId = remember {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
    }
    var userrating by remember { mutableStateOf<Int?>(null) }
    var showRating by remember { mutableStateOf<Double?>(null) }
    var rating by remember { mutableStateOf(false) }
    var ratingError by remember { mutableStateOf<String?>(null) }
    /** written reviews (US 01.13.02) */
    var reviews by remember { mutableStateOf<List<Review>>(emptyList()) }
    var reviewText by remember { mutableStateOf("") }
    var postingReview by remember { mutableStateOf(false) }
    var reviewError by remember { mutableStateOf<String?>(null) }
    /** message to the owner (US 01.14.01) */
    var showMessageDialog by remember { mutableStateOf(false) }
    var sendingMessage by remember { mutableStateOf(false) }
    var messageError by remember { mutableStateOf<String?>(null) }
    var messageSent by remember { mutableStateOf(false) }
    /** winners of this campsite's lottery once it has been drawn, by the owner or automatically */
    var drawnWinners by remember { mutableStateOf<List<String>?>(null) }
    var lotteryDrawn by remember { mutableStateOf(false) }
    /** how many people have joined the lottery, shown on the lottery line */
    var entrantCount by remember { mutableStateOf<Int?>(null) }
    val campsiteQrBitmap = remember(campsite?.id) {
        campsite?.id?.takeIf { it.isNotBlank() }?.let { QRCode.generate(QRCode.campsiteUri(it)) }
    }

    /** Fetch details from Firestore when campsiteId changes */
    LaunchedEffect(campsiteId) {
        if (campsiteId.isNotBlank()) {
            try {
                isLoading = true
                /** draws the winners first if the deadline has passed; a failure here shouldn't hide the campsite */
                runCatching { dbController.resolveLotteryIfDue(campsiteId) }
                val fetched = dbController.getCampsite(campsiteId)
                if (fetched != null) {
                    campsite = fetched
                    showRating = fetched.rating
                    alreadyinLottery =
                        userId != null && dbController.isUserInLottery(campsiteId, userId)
                    userrating = dbController.getUserRating(campsiteId, userId)
                    /** drawn by the owner, automatically, or as part of a shared lottery */
                    lotteryDrawn = dbController.hasLotteryBeenDrawn(campsiteId)
                    val drawn = dbController.getLottery(campsiteId)
                    drawnWinners = when {
                        drawn?.hasBeenDrawn() == true -> drawn.winners
                        fetched.lotteryResolved -> fetched.winners
                        else -> null
                    }
                    reviews = runCatching { dbController.getReviews(campsiteId) }.getOrDefault(emptyList())
                    reviewText = reviews.firstOrNull { it.userId == userId }?.text ?: ""
                    entrantCount = runCatching { dbController.getLotteryEntrants(campsiteId).size }.getOrNull()
                } else {
                    errorMessage = "Campsite not found."
                }
            } catch (e: Exception) {
                errorMessage = "Failed to load campsite: ${e.localizedMessage}"
            } finally {
                isLoading = false
            }
        } else {
            /** Sample fallback data if no ID provided for preview/testing */
            campsite = Campsite(
                id = "sample_1",
                name = "Pine Ridge Campsite",
                location = "Banff National Park, AB",
                maxOccupancy = 6,
                rating = 4.8,
                availableFrom = LocalDate.of(2027, 5, 1),
                availableTo = LocalDate.of(2027, 9, 30)
            )

            isLoading = false
        }
    }


    val site = campsite
    val isOwner = site != null && site.ownerId.isNotBlank() && site.ownerId == userId
    val winners = drawnWinners
    val deadlinePassed = site?.lotteryDeadline?.let { LocalDate.now().isAfter(it) } ?: false

    val onToggle: () -> Unit = {
        if (userId != null && site != null) {
            scope.launch {
                updateLottery = true
                lotteryError = null
                try {
                    if (alreadyinLottery) {
                        dbController.leaveLottery(site.id, userId)
                        alreadyinLottery = false
                        entrantCount = entrantCount?.minus(1)
                    } else {
                        dbController.joinLottery(site.id, userId)
                        alreadyinLottery = true
                        entrantCount = entrantCount?.plus(1)
                    }
                } catch (e: Exception) {
                    lotteryError = "Lottery update failed: ${e.localizedMessage}"
                } finally {
                    updateLottery = false
                }
            }
        }
    }

    if (isLoading || errorMessage != null || site == null) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ScreenHeader(title = "Campsite", onBack = { navController.popBackStack() })
            if (isLoading) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text("Loading campsite details...", color = CampsiteTheme.colors.muted)
                }
            } else {
                InfoCard {
                    Text(
                        text = errorMessage ?: "An error occurred",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Box {
                    /** the big photo, with the back and share buttons floating over it */
                    CampsitePhoto(
                        image = site.image,
                        sceneKey = site.id,
                        contentDescription = "Photo of ${site.name}",
                        modifier = Modifier.fillMaxWidth().height(290.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        PhotoButton(
                            icon = R.drawable.ic_back,
                            description = "Back",
                            onClick = { navController.popBackStack() },
                            modifier = Modifier.testTag("backButton")
                        )
                        if (site.id.isNotBlank()) {
                            PhotoButton(
                                icon = R.drawable.ic_share,
                                description = "Share campsite",
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Check out ${site.name} on clasiCampsite: ${QRCode.campsiteUri(site.id)}"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(share, "Share campsite"))
                                },
                                modifier = Modifier.testTag("shareCampsiteButton")
                            )
                        }
                    }

                    /** the rounded sheet that overlaps the bottom of the photo */
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(top = 266.dp),
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            DetailHeader(site = site, rating = showRating ?: site.rating)
                            AmenityRow(site = site)
                            AboutRow(site = site)
                            LotteryRow(site = site, entrants = entrantCount)

                            lotteryError?.let { message ->
                                Text(
                                    text = message,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.testTag("lotteryErrorText")
                                )
                            }

                            /** owner tools: manage the lottery and show the campsite's QR code (US 02.02.01) */
                            if (isOwner) {
                                InfoCard {
                                    Text("Your campsite", style = MaterialTheme.typography.titleMedium)
                                    Button(
                                        onClick = { navController.navigate("manage_lottery/${site.id}") },
                                        modifier = Modifier.fillMaxWidth().testTag("manageLotteryButton")
                                    ) {
                                        Text("Manage Lottery")
                                    }
                                    if (campsiteQrBitmap != null) {
                                        Text("Campsite QR Code", style = MaterialTheme.typography.titleSmall)
                                        Image(
                                            bitmap = campsiteQrBitmap.asImageBitmap(),
                                            contentDescription = "QR code linking to ${site.name} campsite details",
                                            modifier = Modifier
                                                .align(Alignment.CenterHorizontally)
                                                .size(200.dp)
                                                .testTag("campsiteQrCode")
                                        )
                                        Text(
                                            text = "Scan to open this campsite's details in ClasiCampsite.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CampsiteTheme.colors.muted
                                        )
                                    }
                                }
                            }

                            /** the owner's own rules (US 02.11.01) */
                            val ownerRules = site.rules.lines()
                                .map { it.trim().removePrefix("•").removePrefix("-").trim() }
                                .filter { it.isNotBlank() }
                            if (ownerRules.isNotEmpty()) {
                                InfoCard {
                                    Text("Campsite rules", style = MaterialTheme.typography.titleMedium)
                                    ownerRules.forEach { rule ->
                                        Text("• $rule", style = MaterialTheme.typography.bodyMedium, color = CampsiteTheme.colors.muted)
                                    }
                                }
                            }

                            /** star rating (US 01.13.01) */
                            InfoCard {
                                Text(
                                    text = if (userrating == null) "Rate this campsite" else "Your rating",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    for (star in 1..5) {
                                        val filled = star <= (userrating ?: 0)
                                        Icon(
                                            painter = painterResource(R.drawable.ic_star),
                                            contentDescription = "$star star${if (star > 1) "s" else ""}",
                                            tint = if (filled) CampsiteTheme.colors.star else CampsiteTheme.colors.line,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("star$star")
                                                .clickable(enabled = !rating) {
                                                    scope.launch {
                                                        rating = true
                                                        ratingError = null
                                                        try {
                                                            showRating = dbController.rateCampsite(site.id, userId, star)
                                                            userrating = star
                                                        } catch (e: Exception) {
                                                            ratingError = "Rating failed: ${e.localizedMessage}"
                                                        } finally {
                                                            rating = false
                                                        }
                                                    }
                                                }
                                        )
                                    }
                                }
                                ratingError?.let {
                                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                }
                            }

                            if (campsiteId.isNotBlank()) {
                                /** message the owner (US 01.14.01), not shown to the owner themselves */
                                if (site.ownerId.isNotBlank() && !isOwner) {
                                    OutlinedButton(
                                        onClick = { showMessageDialog = true; messageError = null; messageSent = false },
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("messageOwnerButton")
                                    ) {
                                        Icon(painter = painterResource(R.drawable.ic_message), contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text("Message the owner", modifier = Modifier.padding(start = 8.dp))
                                    }
                                    if (messageSent) {
                                        Text(
                                            "Message sent!",
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.testTag("messageSentText")
                                        )
                                    }
                                }

                                /** written reviews (US 01.13.02) */
                                SectionHeader(title = "Reviews")
                                InfoCard {
                                    OutlinedTextField(
                                        value = reviewText,
                                        onValueChange = { if (it.length <= 1000) reviewText = it },
                                        label = { Text("Write a review") },
                                        supportingText = { Text("${reviewText.length}/1000") },
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier.fillMaxWidth().testTag("reviewField")
                                    )
                                    Button(
                                        enabled = !postingReview && reviewText.isNotBlank() && userId != null,
                                        onClick = {
                                            scope.launch {
                                                postingReview = true
                                                reviewError = null
                                                try {
                                                    val name = dbController.getUser(userId).name.ifBlank { "Anonymous" }
                                                    dbController.postReview(site.id, userId, name, reviewText)
                                                    reviews = dbController.getReviews(site.id)
                                                } catch (e: Exception) {
                                                    reviewError = e.localizedMessage
                                                } finally {
                                                    postingReview = false
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("postReviewButton")
                                    ) {
                                        Text(if (postingReview) "Posting..." else "Post review")
                                    }
                                    reviewError?.let {
                                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                    }
                                }

                                if (reviews.isEmpty()) {
                                    Text("No reviews yet.", color = CampsiteTheme.colors.muted, modifier = Modifier.testTag("noReviewsText"))
                                } else {
                                    reviews.forEachIndexed { index, review ->
                                        InfoCard(modifier = Modifier.testTag("review_$index")) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                InitialsAvatar(name = review.userName, size = 36.dp)
                                                Text(review.userName, style = MaterialTheme.typography.titleSmall)
                                            }
                                            Text(review.text, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }

        /** the price bar along the bottom with the main lottery action (US 01.02.01, US 01.02.02) */
        BottomActionBar {
            Column(modifier = Modifier.weight(1f)) {
                PriceText(price = site.pricePerNight, large = true)
                when {
                    isOwner -> StatusLine("You own this campsite.", "ownerLotteryMessage")
                    winners != null && userId in winners ->
                        StatusLine("You won this lottery! Open Reservations to pick your dates.", "lotteryResultText")
                    deadlinePassed && !lotteryDrawn -> StatusLine("Registration for this lottery is closed.", "lotteryResultText")
                    lotteryDrawn -> StatusLine("This lottery has already been drawn.", "lotteryClosedText")
                }
            }
            val canToggle = !isOwner && !(winners != null && userId in winners) && !(deadlinePassed && !lotteryDrawn) && !lotteryDrawn
            if (canToggle) {
                if (alreadyinLottery) {
                    OutlinedButton(
                        onClick = onToggle,
                        enabled = !updateLottery && userId != null,
                        modifier = Modifier.height(52.dp).testTag("leaveLotteryButton")
                    ) {
                        Text(if (updateLottery) "Leaving..." else "Leave lottery")
                    }
                } else {
                    Button(
                        onClick = onToggle,
                        enabled = !updateLottery && userId != null,
                        modifier = Modifier.height(52.dp).testTag("joinLotteryButton")
                    ) {
                        Text(if (updateLottery) "Joining..." else "Join lottery")
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_right),
                            contentDescription = null,
                            modifier = Modifier.padding(start = 4.dp).size(18.dp)
                        )
                    }
                }
            }
        }
    }

    if (showMessageDialog) {
        MessageReserverDialog(
            recipientName = "the owner",
            isSending = sendingMessage,
            error = messageError,
            onDismiss = { showMessageDialog = false },
            onSend = { text ->
                scope.launch {
                    sendingMessage = true
                    messageError = null
                    try {
                        dbController.sendMessageToOwner(userId, site.id, text)
                        showMessageDialog = false
                        messageSent = true
                    } catch (e: Exception) {
                        messageError = e.localizedMessage
                    } finally {
                        sendingMessage = false
                    }
                }
            }
        )
    }
}

/**
 * A round see-through dark button that floats over the campsite photo.
 *
 * @param icon the button's icon
 * @param description what the button does, for screen readers
 * @param onClick called when it is tapped
 * @param modifier extra modifiers such as a testTag
 */
@Composable
private fun PhotoButton(@DrawableRes icon: Int, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(42.dp),
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.35f),
        contentColor = Color.White
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painter = painterResource(icon), contentDescription = description, modifier = Modifier.size(20.dp))
        }
    }
}

/**
 * The campsite's name and place on the left and its rating pill on the right. The name keeps
 * the old title's testTag so the tests can wait for the page to load.
 *
 * @param site the campsite
 * @param rating the average rating to show
 */
@Composable
private fun DetailHeader(site: Campsite, rating: Double) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(modifier = Modifier.testTag("campsiteDetailsTitle")) {
                Text(
                    text = site.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("campsiteName")
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_pin),
                    contentDescription = null,
                    tint = CampsiteTheme.colors.muted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = site.location,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CampsiteTheme.colors.muted,
                    modifier = Modifier.testTag("campsiteLocation")
                )
            }
        }
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, CampsiteTheme.colors.line)
        ) {
            val star = CampsiteTheme.colors.star
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = star)) { append("★") }
                    append(" $rating / 5.0")
                },
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp).testTag("campsiteRating")
            )
        }
    }
}

/**
 * A row of round amenity icons: how many guests fit, then up to four of the campsite's tags.
 *
 * @param site the campsite
 */
@Composable
private fun AmenityRow(site: Campsite) {
    val tags = site.tags.map { it.trim() }.filter { it.isNotBlank() }.take(4)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Amenity(icon = R.drawable.ic_people, label = "${site.maxOccupancy} people", tag = "campsiteMaxOccupancy")
            tags.forEach { tag ->
                Amenity(icon = amenityIcon(tag), label = tag.replaceFirstChar { it.uppercase() })
            }
            repeat(4 - tags.size) { Spacer(modifier = Modifier.weight(1f)) }
        }
        HorizontalDivider(color = CampsiteTheme.colors.line)
    }
}

/**
 * One amenity: an icon in a ring with a word under it.
 *
 * @param icon the icon
 * @param label the word under it
 * @param tag testTag for the word, or null for none
 */
@Composable
private fun RowScope.Amenity(@DrawableRes icon: Int, label: String, tag: String? = null) {
    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .border(1.dp, CampsiteTheme.colors.line, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = CampsiteTheme.colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (tag != null) Modifier.testTag(tag) else Modifier
        )
    }
}

/**
 * "About this campsite" with the owner's description, and a small map tile that opens the
 * campsite's location in a maps app (US 02.01.02).
 *
 * @param site the campsite
 */
@Composable
private fun AboutRow(site: Campsite) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    val description = site.description.ifBlank { "The owner hasn't added a description yet." }
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("About this campsite", style = MaterialTheme.typography.titleMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = CampsiteTheme.colors.muted,
                maxLines = if (expanded) Int.MAX_VALUE else 4,
                overflow = TextOverflow.Ellipsis
            )
            if (description.length > 160) {
                Text(
                    text = if (expanded) "Show less" else "Read more ›",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { expanded = !expanded }
                )
            }
        }
        val mapLink = site.mapLink()
        if (mapLink != null) {
            val webLink = site.webMapLink()
            MapTile(
                onClick = {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mapLink)))
                    } catch (e: ActivityNotFoundException) {
                        if (webLink != null) {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webLink)))
                        }
                    }
                },
                description = "Map of ${site.name}. Opens your maps app."
            )
        }
    }
}

/**
 * A small drawn map with a pin, like the design's map preview. Tapping it opens the real map.
 *
 * @param onClick called when the tile is tapped
 * @param description what the tile does, for screen readers
 */
@Composable
private fun MapTile(onClick: () -> Unit, description: String) {
    val road = CampsiteTheme.colors.line
    val water = MaterialTheme.colorScheme.primaryContainer
    Surface(
        onClick = onClick,
        modifier = Modifier.size(width = 104.dp, height = 112.dp).semantics { contentDescription = description }.testTag("mapPreview"),
        shape = MaterialTheme.shapes.medium,
        color = CampsiteTheme.colors.highlightSoft
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawPath(
                    Path().apply {
                        moveTo(0f, h * 0.27f)
                        cubicTo(w * 0.3f, h * 0.36f, w * 0.5f, h * 0.18f, w, h * 0.32f)
                    },
                    color = road,
                    style = Stroke(width = 6.dp.toPx())
                )
                drawPath(
                    Path().apply {
                        moveTo(w * 0.2f, 0f)
                        cubicTo(w * 0.3f, h * 0.45f, w * 0.6f, h * 0.62f, w * 0.48f, h)
                    },
                    color = road,
                    style = Stroke(width = 4.dp.toPx())
                )
                drawPath(
                    Path().apply {
                        moveTo(w * 0.58f, h * 0.62f)
                        cubicTo(w * 0.72f, h * 0.54f, w * 0.9f, h * 0.67f, w, h * 0.62f)
                        lineTo(w, h)
                        lineTo(w * 0.67f, h)
                        close()
                    },
                    color = water
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_pin),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

/**
 * The lottery line: when it is drawn, how many spots and entrants, and the campsite's dates.
 *
 * @param site the campsite
 * @param entrants how many people have joined, or null if unknown
 */
@Composable
private fun LotteryRow(site: Campsite, entrants: Int?) {
    val format = DateTimeFormatter.ofPattern("MMM d", Locale.US)
    val parts = buildList {
        site.lotteryDeadline?.let { add("Draw after ${it.format(format)}") }
        if (site.numberOfWinners > 0) add(if (site.numberOfWinners == 1) "1 spot" else "${site.numberOfWinners} spots")
        if (entrants != null) add("$entrants entered")
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        HorizontalDivider(color = CampsiteTheme.colors.line)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Lottery", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = parts.joinToString(" · ").ifBlank { "Join for a chance to book" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = CampsiteTheme.colors.muted
                )
            }
            if (site.availableFrom.year > 1970) {
                Text(
                    text = "${site.availableFrom.format(format)} – ${site.availableTo.format(format)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

/**
 * A short grey line under the price explaining why there is no join button.
 *
 * @param text the line
 * @param tag its testTag
 */

/**
 * The following owner/post-draw lottery join restrictions and scroll fixes are from Google, Gemini,
 * "I want to show campsite status to prevent post-draw users from joining a campsite lottery", 2026-11-30
 */
@Composable
private fun StatusLine(text: String, tag: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = CampsiteTheme.colors.muted,
        modifier = Modifier.testTag(tag)
    )
}
