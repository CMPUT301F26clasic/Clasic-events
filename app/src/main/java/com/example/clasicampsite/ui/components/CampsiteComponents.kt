/**
 * Purpose: Shared building blocks from the Campsite design that every screen uses: the screen
 * header with a round back button, campsite photo cards, status pills, star ratings, prices,
 * section titles, white info cards, filter chips, initials badges, the bottom price bar and the
 * main bottom navigation bar with its raised QR scan button.
 * Outstanding issues: None.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-28: "Fix the leftover merge errors and add the Campsite UI theme"
 *   (AI_Usage.md Claude #24)
 * - Claude (Anthropic), 2026-11-29: Cartoon campsite pictures (AI_Usage.md Claude #29)
 */
package com.example.clasicampsite.ui.components

import android.graphics.BitmapFactory
import android.widget.Toast
import android.util.Base64
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.clasicampsite.QRScanner
import com.example.clasicampsite.R
import com.example.clasicampsite.ui.theme.CampsiteTheme
import java.util.Locale

/**
 * Turns a picture saved as Base64 text back into an image.
 *
 * @param text the Base64 picture, or "" for none
 * @return the image, or null if there is no picture or it can't be read
 */
fun decodeBase64Image(text: String): ImageBitmap? {
    if (text.isBlank()) return null
    return try {
        val bytes = Base64.decode(text, Base64.NO_WRAP)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (e: IllegalArgumentException) {
        null
    }
}

/**
 * A round white button holding one icon, like the design's back and bell buttons.
 *
 * @param icon the drawable icon to show
 * @param contentDescription what the button does, read out by screen readers
 * @param onClick called when the button is tapped
 * @param modifier extra modifiers such as a testTag
 * @param showDot whether to show a small dot, for example for unread alerts
 */
@Composable
fun RoundIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDot: Boolean = false,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(46.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, CampsiteTheme.colors.line),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                modifier = Modifier.size(20.dp),
            )
            if (showDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 11.dp, end = 12.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(CampsiteTheme.colors.star)
                )
            }
        }
    }
}

/**
 * The top of a screen: an optional round back button, a bold title with an optional line under
 * it, and optional buttons on the right.
 *
 * @param title the screen's title
 * @param modifier extra modifiers for the whole row
 * @param onBack called when back is tapped, or null to hide the back button
 * @param subtitle a short line under the title, or null for none
 * @param backTag testTag for the back button, kept as "backButton" so existing tests work
 * @param titleTag testTag for the title text, or null for none
 * @param actions buttons shown at the right end
 */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    backTag: String = "backButton",
    titleTag: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onBack != null) {
            RoundIconButton(
                icon = R.drawable.ic_back,
                contentDescription = "Back",
                onClick = onBack,
                modifier = Modifier.testTag(backTag),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                modifier = if (titleTag != null) Modifier.testTag(titleTag) else Modifier,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = CampsiteTheme.colors.muted,
                )
            }
        }
        actions()
    }
}

/** The cartoon campsite scenes from the mockups, shown for campsites with no uploaded photo. */
private val campsiteScenes = listOf(
    R.drawable.scene_sunset_lake,
    R.drawable.scene_alpine_meadow,
    R.drawable.scene_misty_forest,
    R.drawable.scene_night_sky,
)

/**
 * Picks the cartoon scene for a campsite with no photo. The same [sceneKey] (the campsite's ID)
 * always gets the same scene, so a campsite looks the same on every screen.
 *
 * @param sceneKey the campsite's ID, or "" if it isn't known
 * @return one of the scene drawables
 */
@DrawableRes
fun campsiteScene(sceneKey: String): Int =
    campsiteScenes[(sceneKey.hashCode() and Int.MAX_VALUE) % campsiteScenes.size]

/**
 * A campsite's photo, cropped to fill its box. Campsites with no photo get one of the cartoon
 * scenes from the mockups instead, picked by [sceneKey].
 *
 * @param image the campsite's Base64 photo, or "" for none
 * @param modifier size and shape of the photo, for example height and clip
 * @param contentDescription what the photo shows, or null if it's only decoration
 * @param sceneKey the campsite's ID, used to pick its cartoon scene when it has no photo
 */
@Composable
fun CampsitePhoto(
    image: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    sceneKey: String = "",
) {
    val bitmap = remember(image) { decodeBase64Image(image) }
    Box(
        modifier = modifier.background(CampsiteTheme.colors.photoPlaceholder),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            // No photo: show the campsite's cartoon scene, framed a little low so the tent stays in view.
            Image(
                painter = painterResource(campsiteScene(sceneKey)),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, 0.3f),
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

/** The colour sets a [StatusPill] can use. */
enum class PillTone {
    /** pale teal, for "Active" and other good states */
    Primary,

    /** pink, for "You won" and "Lottery open" */
    Highlight,

    /** pale red, for "Cancelled" and "Rejected" */
    Danger,

    /** grey, for "Completed" and other finished states */
    Neutral,
}

/**
 * A small rounded label showing a status, like "Active" or "Lottery open".
 *
 * @param text the words on the pill
 * @param modifier extra modifiers such as a testTag
 * @param tone which colour set to use
 */
@Composable
fun StatusPill(text: String, modifier: Modifier = Modifier, tone: PillTone = PillTone.Primary) {
    val extras = CampsiteTheme.colors
    val scheme = MaterialTheme.colorScheme
    val (background, content) = when (tone) {
        PillTone.Primary -> scheme.primaryContainer to scheme.onPrimaryContainer
        PillTone.Highlight -> extras.highlight to extras.onHighlight
        PillTone.Danger -> scheme.errorContainer to scheme.onErrorContainer
        PillTone.Neutral -> extras.neutral to extras.onNeutral
    }
    Surface(modifier = modifier, shape = CircleShape, color = background, contentColor = content) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/**
 * A star and the campsite's rating, with optional words after it such as the location.
 *
 * @param rating the average rating, 0 if nobody has rated it yet
 * @param modifier extra modifiers
 * @param prefix words shown before the star, such as "Banff, AB ·", or null for none
 */
@Composable
fun RatingText(rating: Double, modifier: Modifier = Modifier, prefix: String? = null) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (prefix != null) {
            Text(
                text = prefix,
                style = MaterialTheme.typography.bodySmall,
                color = CampsiteTheme.colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_star),
            contentDescription = null,
            tint = CampsiteTheme.colors.star,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = if (rating > 0) String.format(Locale.US, "%.1f", rating) else "New",
            style = MaterialTheme.typography.bodySmall,
            color = CampsiteTheme.colors.muted,
        )
    }
}

/**
 * Formats a price in dollars, leaving off ".00" for whole numbers.
 *
 * @param price the price in dollars
 * @return the price as text, like "$38" or "$38.50"
 */
fun formatPrice(price: Double): String =
    if (price % 1.0 == 0.0) "$${price.toLong()}" else String.format(Locale.US, "$%.2f", price)

/**
 * A price in bold teal followed by a small grey word, like "$38 / night".
 *
 * @param price the price in dollars
 * @param modifier extra modifiers
 * @param suffix the words after the price
 * @param large whether to use the big size from the bottom price bar
 */
@Composable
fun PriceText(price: Double, modifier: Modifier = Modifier, suffix: String = " / night", large: Boolean = false) {
    val primary = MaterialTheme.colorScheme.primary
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = primary, fontWeight = FontWeight.Bold, fontSize = if (large) 22.sp else 17.sp)) {
                append(formatPrice(price))
            }
            append(suffix)
        },
        style = MaterialTheme.typography.bodySmall,
        color = CampsiteTheme.colors.muted,
        modifier = modifier,
    )
}

/**
 * A bold section title with an optional link on the right, like "Popular campsites  View all".
 *
 * @param title the section's title
 * @param modifier extra modifiers
 * @param actionLabel words on the link, or null for no link
 * @param onAction called when the link is tapped
 * @param actionTag testTag for the link, or null for none
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
    actionTag: String? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        if (actionLabel != null) {
            TextButton(
                onClick = onAction,
                modifier = if (actionTag != null) Modifier.testTag(actionTag) else Modifier,
            ) {
                Text(actionLabel)
            }
        }
    }
}

/**
 * A white card with a thin pink border and padding, for grouping things on a screen.
 *
 * @param modifier extra modifiers such as a testTag
 * @param onClick called when the card is tapped, or null if it can't be tapped
 * @param content what goes inside the card
 */
@Composable
fun InfoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    val border = BorderStroke(1.dp, CampsiteTheme.colors.line)
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = colors, border = border) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
        }
    } else {
        Card(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = colors, border = border) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
        }
    }
}

/**
 * A campsite card with a big photo on top and its name, place, rating and price under it, as on
 * the Home and Browse screens.
 *
 * @param name the campsite's name
 * @param location where the campsite is
 * @param rating the average rating
 * @param price the price per night
 * @param image the campsite's Base64 photo, or "" for none
 * @param onClick called when the card is tapped
 * @param modifier extra modifiers such as a testTag
 * @param badge words on a pink pill over the photo, like "Lottery open", or null for none
 * @param photoHeight how tall the photo is
 * @param details the grey line under the name, like "Banff, AB · up to 6", or null to show
 * just the location
 * @param sceneKey the campsite's ID, used to pick its cartoon scene when it has no photo
 * @param footer extra content under the price row, such as buttons
 */
@Composable
fun CampsiteCard(
    name: String,
    location: String,
    rating: Double,
    price: Double,
    image: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    photoHeight: Dp = 160.dp,
    details: String? = null,
    sceneKey: String = "",
    footer: @Composable ColumnScope.() -> Unit = {},
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, CampsiteTheme.colors.line),
    ) {
        Box {
            CampsitePhoto(
                image = image,
                sceneKey = sceneKey,
                contentDescription = "Photo of $name",
                modifier = Modifier.fillMaxWidth().height(photoHeight),
            )
            if (badge != null) {
                StatusPill(
                    text = badge,
                    tone = PillTone.Highlight,
                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                )
            }
        }
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val line = details ?: location
                    RatingText(rating = rating, prefix = if (line.isNotBlank()) "$line ·" else null)
                }
                PriceText(price = price)
            }
            footer()
        }
    }
}

/**
 * A small campsite card for side-scrolling rows, like "Popular campsites" on Home.
 *
 * @param name the campsite's name
 * @param rating the average rating
 * @param price the price per night
 * @param image the campsite's Base64 photo, or "" for none
 * @param onClick called when the card is tapped
 * @param modifier extra modifiers such as a testTag
 * @param sceneKey the campsite's ID, used to pick its cartoon scene when it has no photo
 */
@Composable
fun SmallCampsiteCard(
    name: String,
    rating: Double,
    price: Double,
    image: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sceneKey: String = "",
) {
    Card(
        onClick = onClick,
        modifier = modifier.width(150.dp),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, CampsiteTheme.colors.line),
    ) {
        CampsitePhoto(image = image, sceneKey = sceneKey, modifier = Modifier.fillMaxWidth().height(84.dp))
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            RatingText(rating = rating, prefix = null)
            Text(
                text = "${formatPrice(price)} / night",
                style = MaterialTheme.typography.bodySmall,
                color = CampsiteTheme.colors.muted,
            )
        }
    }
}

/**
 * The white bar along the bottom of a screen, holding things like the price and the main button.
 *
 * @param modifier extra modifiers
 * @param content what goes in the bar, laid out in a row
 */
@Composable
fun BottomActionBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Surface(modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
        Column {
            HorizontalDivider(color = CampsiteTheme.colors.line)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
        }
    }
}

/** The four tabs of the main bottom bar. */
enum class MainTab {
    /** the Home screen */
    Home,

    /** the campsite list */
    Browse,

    /** the user's reservations */
    Trips,

    /** the Profile screen */
    Profile,
}

/**
 * The main bottom bar from the Campsite design: Home and Browse, a raised round QR scan button in
 * the middle (US 01.12.01), then Trips and Profile. Tapping a tab opens that screen on top of Home,
 * so Back always returns to Home.
 *
 * @param navController used to open the tab's screen
 * @param selected the tab for the screen that is showing
 * @param homeTag testTag for the Home tab
 * @param browseTag testTag for the Browse tab
 * @param tripsTag testTag for the Trips tab
 * @param profileTag testTag for the Profile tab
 * @param scanTag testTag for the scan button
 * @param onScanError called with a message when a scan fails or the code isn't a campsite
 */
@Composable
fun MainNavBar(
    navController: NavController,
    selected: MainTab,
    homeTag: String = "navHome",
    browseTag: String = "navBrowse",
    tripsTag: String = "navTrips",
    profileTag: String = "navProfile",
    scanTag: String = "scanQrButton",
    onScanError: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val open: (MainTab, String) -> Unit = { tab, route ->
        if (tab != selected) {
            if (tab == MainTab.Home) {
                navController.popBackStack("home", inclusive = false)
            } else {
                navController.navigate(route) {
                    popUpTo("home")
                    launchSingleTop = true
                }
            }
        }
    }
    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
            Column {
                HorizontalDivider(color = CampsiteTheme.colors.line)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NavTab("Home", R.drawable.ic_home, selected == MainTab.Home, homeTag) { open(MainTab.Home, "home") }
                    NavTab("Browse", R.drawable.ic_search, selected == MainTab.Browse, browseTag) { open(MainTab.Browse, "campsites") }
                    Spacer(modifier = Modifier.weight(1f))
                    NavTab("Trips", R.drawable.ic_tent, selected == MainTab.Trips, tripsTag) { open(MainTab.Trips, "reservations") }
                    NavTab("Profile", R.drawable.ic_profile, selected == MainTab.Profile, profileTag) { open(MainTab.Profile, "profile") }
                }
            }
        }
        /** the raised scan button sits over the middle of the bar */
        Surface(
            onClick = {
                QRScanner.scan(
                    context = context,
                    onCampsite = { campsiteId -> navController.navigate("campsite_detail/$campsiteId") },
                    onError = { message ->
                        if (onScanError != null) {
                            onScanError(message)
                        } else {
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-26).dp)
                .size(62.dp)
                .testTag(scanTag),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            border = BorderStroke(4.dp, MaterialTheme.colorScheme.background),
            shadowElevation = 4.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_qr),
                    contentDescription = "Scan a campsite QR code",
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/**
 * One tab in [MainNavBar]: an icon over a word, teal when it is the open screen.
 *
 * @param label the tab's name
 * @param icon the tab's icon
 * @param isSelected whether this tab's screen is showing
 * @param tag testTag for the tab
 * @param onClick called when the tab is tapped
 */
@Composable
private fun RowScope.NavTab(label: String, @DrawableRes icon: Int, isSelected: Boolean, tag: String, onClick: () -> Unit) {
    val color = if (isSelected) MaterialTheme.colorScheme.primary else CampsiteTheme.colors.muted
    Surface(
        onClick = onClick,
        modifier = Modifier.weight(1f).height(56.dp).testTag(tag),
        color = MaterialTheme.colorScheme.surface,
        contentColor = color,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(22.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}

/**
 * A round pill button like the design's filter chips: teal when selected, white with a thin pink
 * border when not.
 *
 * @param label the words on the chip
 * @param selected whether the chip is turned on
 * @param onClick called when the chip is tapped
 * @param modifier extra modifiers such as a testTag
 * @param icon an icon before the words, or null for none
 */
@Composable
fun PillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = CircleShape,
        color = if (selected) scheme.primary else scheme.surface,
        contentColor = if (selected) scheme.onPrimary else scheme.onSurface,
        border = BorderStroke(1.dp, if (selected) scheme.primary else CampsiteTheme.colors.line),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) {
                Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(15.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}

/**
 * A round badge with someone's initials, like "JL" for Jordan Lee, or "?" when there is no name.
 *
 * @param name the person's name
 * @param modifier extra modifiers
 * @param tone the badge colours
 * @param size how wide the badge is
 */
@Composable
fun InitialsAvatar(name: String, modifier: Modifier = Modifier, tone: PillTone = PillTone.Primary, size: Dp = 44.dp) {
    val extras = CampsiteTheme.colors
    val scheme = MaterialTheme.colorScheme
    val (background, content) = when (tone) {
        PillTone.Primary -> scheme.primaryContainer to scheme.onPrimaryContainer
        PillTone.Highlight -> extras.highlightSoft to extras.onHighlightSoft
        PillTone.Danger -> scheme.errorContainer to scheme.onErrorContainer
        PillTone.Neutral -> extras.neutral to extras.onNeutral
    }
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(background),
        contentAlignment = Alignment.Center,
    ) {
        Text(initialsOf(name), style = MaterialTheme.typography.titleSmall, color = content)
    }
}

/**
 * The first letters of the first two words of [name], like "JL" for "Jordan Lee".
 *
 * @param name a person's name
 * @return up to two capital letters, or "?" if the name is blank
 */
fun initialsOf(name: String): String {
    val letters = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2).map { it.first().uppercaseChar() }
    return if (letters.isEmpty()) "?" else letters.joinToString("")
}

/**
 * A small grey heading in capitals, like "TODAY" or "RECENTLY ENDED".
 *
 * @param text the heading
 * @param modifier extra modifiers such as a testTag
 */
@Composable
fun CapsLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(Locale.US),
        style = MaterialTheme.typography.labelLarge,
        color = CampsiteTheme.colors.muted,
        letterSpacing = 0.6.sp,
        modifier = modifier,
    )
}

/**
 * Picks the icon for a campsite tag such as "fire pit" or "pets", for the amenity row on a
 * campsite's details.
 *
 * @param tag one of the campsite's tags
 * @return the matching icon, or the tent icon when none fits
 */
@DrawableRes
fun amenityIcon(tag: String): Int {
    val t = tag.lowercase(Locale.US)
    return when {
        "fire" in t -> R.drawable.ic_fire
        "water" in t || "shower" in t -> R.drawable.ic_water
        "pet" in t || "dog" in t -> R.drawable.ic_paw
        "park" in t || "rv" in t || "car" in t -> R.drawable.ic_car
        "lake" in t || "river" in t || "beach" in t || "boat" in t -> R.drawable.ic_waves
        "wifi" in t || "power" in t -> R.drawable.ic_star
        else -> R.drawable.ic_tent
    }
}
