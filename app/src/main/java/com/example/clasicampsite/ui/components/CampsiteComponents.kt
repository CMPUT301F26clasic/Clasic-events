/**
 * Purpose: Shared building blocks from the Campsite design that every screen uses: the screen
 * header with a round back button, campsite photo cards, status pills, star ratings, prices,
 * section titles, white info cards, the bottom price bar and the main bottom navigation bar.
 * Outstanding issues: None.
 */
package com.example.clasicampsite.ui.components

import android.graphics.BitmapFactory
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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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

/**
 * A campsite's photo, cropped to fill its box. Campsites with no photo get a pale box with a
 * tent icon instead.
 *
 * @param image the campsite's Base64 photo, or "" for none
 * @param modifier size and shape of the photo, for example height and clip
 * @param contentDescription what the photo shows, or null if it's only decoration
 */
@Composable
fun CampsitePhoto(
    image: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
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
            Icon(
                painter = painterResource(R.drawable.ic_tent),
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                modifier = Modifier.size(36.dp),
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
                    RatingText(rating = rating, prefix = if (location.isNotBlank()) "$location ·" else null)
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
 */
@Composable
fun SmallCampsiteCard(
    name: String,
    rating: Double,
    price: Double,
    image: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier.width(150.dp),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, CampsiteTheme.colors.line),
    ) {
        CampsitePhoto(image = image, modifier = Modifier.fillMaxWidth().height(84.dp))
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
 * The main bottom navigation bar with Home, Browse, Trips and Profile. Tapping a tab opens that
 * screen on top of Home, so Back always returns to Home.
 *
 * @param navController used to open the tab's screen
 * @param selected the tab for the screen that is showing
 * @param homeTag testTag for the Home tab
 * @param browseTag testTag for the Browse tab
 * @param tripsTag testTag for the Trips tab
 * @param profileTag testTag for the Profile tab
 */
@Composable
fun MainNavBar(
    navController: NavController,
    selected: MainTab,
    homeTag: String = "navHome",
    browseTag: String = "navBrowse",
    tripsTag: String = "navTrips",
    profileTag: String = "navProfile",
) {
    val tabs = listOf(
        Triple(MainTab.Home, "Home", R.drawable.ic_home) to ("home" to homeTag),
        Triple(MainTab.Browse, "Browse", R.drawable.ic_search) to ("campsites" to browseTag),
        Triple(MainTab.Trips, "Trips", R.drawable.ic_tent) to ("reservations" to tripsTag),
        Triple(MainTab.Profile, "Profile", R.drawable.ic_profile) to ("profile" to profileTag),
    )
    Column {
        HorizontalDivider(color = CampsiteTheme.colors.line)
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            tabs.forEach { (tab, target) ->
                val (which, label, icon) = tab
                val (route, tag) = target
                NavigationBarItem(
                    selected = which == selected,
                    onClick = {
                        if (which != selected) {
                            if (which == MainTab.Home) {
                                navController.popBackStack("home", inclusive = false)
                            } else {
                                navController.navigate(route) {
                                    popUpTo("home")
                                    launchSingleTop = true
                                }
                            }
                        }
                    },
                    icon = { Icon(painter = painterResource(icon), contentDescription = null) },
                    label = { Text(label) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = CampsiteTheme.colors.muted,
                        unselectedTextColor = CampsiteTheme.colors.muted,
                    ),
                    modifier = Modifier.testTag(tag),
                )
            }
        }
    }
}
