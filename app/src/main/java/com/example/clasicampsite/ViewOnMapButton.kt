/**
 * Purpose: A "View on map" button for the campsite details screen, so entrants can see a
 * campsite's location on a map (geolocation feature, US 02.01.02). It opens the phone's maps
 * app at the location the owner set, or Google Maps in the browser if there is no maps app.
 * Outstanding issues: Only shows when the owner has set a map location for the campsite.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-29: "Finish the remaining user stories: admin
 *   ratings/reviews/photos, shared lotteries with other owners, campsite rules, map and calendar"
 *   (AI_Usage.md Claude #26)
 */
package com.example.clasicampsite

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.clasicampsite.model.Campsite

/**
 * Shows a full-width "View on map" button for [campsite], or nothing if it has no map location.
 *
 * @param campsite the campsite whose location to open
 * @param modifier extra modifiers for the button
 */
@Composable
fun ViewOnMapButton(campsite: Campsite, modifier: Modifier = Modifier) {
    val mapLink = campsite.mapLink() ?: return
    val webLink = campsite.webMapLink()
    val context = LocalContext.current
    OutlinedButton(
        onClick = {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mapLink)))
            } catch (e: ActivityNotFoundException) {
                if (webLink != null) {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webLink)))
                }
            }
        },
        modifier = modifier.fillMaxWidth().testTag("viewOnMapButton"),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_pin),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Text("View on map", modifier = Modifier.padding(start = 8.dp))
    }
}
