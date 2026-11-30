/**
 * Purpose: The admin screen that lists campsite star ratings and written reviews and lets an
 * admin remove ones that violate app policy after confirming: ratings (US 03.09.01) and
 * written reviews (US 03.10.01). Removing a rating updates the campsite's average.
 * Only admins can use it; everyone else sees "Admins only" (US 03.11.01).
 * Outstanding issues: None.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-29: "Finish the remaining user stories: admin
 *   ratings/reviews/photos, shared lotteries with other owners, campsite rules, map and calendar"
 *   (AI_Usage.md Claude #26)
 */
package com.example.clasicampsite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import com.example.clasicampsite.model.CampsiteReview
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.PillTone
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.components.StatusPill
import com.example.clasicampsite.ui.theme.CampsiteTheme

/**
 * The admin's list of campsite ratings and reviews that can be moderated for policy violations.
 *
 * @param navController used to go back
 */
@Composable
fun AdminReviewsScreen(navController: NavController) {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) {
        allowed = AdminAccess.isAdmin(context)
    }
    if (allowed != true) {
        AdminOnlyMessage(navController, checking = allowed == null)
        return
    }

    val viewModel: AdminReviewsViewModel = viewModel()
    var reviewToRemove by remember { mutableStateOf<CampsiteReview?>(null) }
    /** "all", "ratings" or "reviews" */
    var shownKind by remember { mutableStateOf("all") }
    val shown = when (shownKind) {
        "ratings" -> viewModel.reviews.filter { !it.written }
        "reviews" -> viewModel.reviews.filter { it.written }
        else -> viewModel.reviews
    }

    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ScreenHeader(
            title = "All campsite reviews",
            subtitle = "Admin: star ratings and written reviews",
            titleTag = "adminReviewsTitle",
            onBack = { navController.popBackStack() },
        )
        if (viewModel.message.isNotEmpty()) {
            Text(viewModel.message, style = MaterialTheme.typography.bodyMedium)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("all" to "All", "ratings" to "Star ratings", "reviews" to "Written reviews").forEach { (kind, label) ->
                FilterChip(
                    selected = shownKind == kind,
                    onClick = { shownKind = kind },
                    label = { Text(label) },
                    modifier = Modifier.testTag("reviewFilter_$kind"),
                )
            }
        }

        if (!viewModel.loaded) {
            Text("Loading...", color = CampsiteTheme.colors.muted)
        } else if (shown.isEmpty()) {
            Text("No reviews yet.", color = CampsiteTheme.colors.muted, modifier = Modifier.testTag("noReviewsText"))
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).testTag("adminReviewList"),
            ) {
                items(
                    shown,
                    key = { "${it.campsiteId}_${it.userId}_${it.written}" },
                ) { review ->
                    val cardTag = if (review.written) "writtenReviewCard" else "reviewCard"
                    InfoCard(modifier = Modifier.testTag("${cardTag}_${review.campsiteId}_${review.userId}")) {
                        Text(
                            text = review.campsiteName.ifBlank { review.campsiteId },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        StatusPill(
                            text = if (review.written) "Written review" else "Star rating",
                            tone = if (review.written) PillTone.Neutral else PillTone.Primary,
                        )
                        if (review.written) {
                            Text("Review: ${review.comment}", style = MaterialTheme.typography.bodyMedium)
                        } else {
                            Text("Rating: ${review.rating} / 5", style = MaterialTheme.typography.bodyMedium)
                            if (review.comment.isNotBlank()) {
                                Text("Comment: ${review.comment}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Text(
                            "Reviewer ID: ${review.userId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CampsiteTheme.colors.muted,
                        )
                        TextButton(
                            onClick = { reviewToRemove = review },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.testTag(
                                if (review.written) "removeReviewButton_${review.campsiteId}_${review.userId}"
                                else "removeRatingButton_${review.campsiteId}_${review.userId}"
                            ),
                        ) {
                            Text(if (review.written) "Remove review" else "Remove rating")
                        }
                    }
                }
            }
        }
    }

    val target = reviewToRemove
    if (target != null) {
        AlertDialog(
            onDismissRequest = { reviewToRemove = null },
            title = { Text(if (target.written) "Remove review?" else "Remove rating?") },
            text = {
                Text(
                    if (target.written) "This deletes the written review for violating app policy."
                    else "This deletes the star rating for violating app policy and updates the campsite's average rating."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.removeReview(target)
                        reviewToRemove = null
                    },
                    modifier = Modifier.testTag("confirmRemoveReviewButton"),
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewToRemove = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}
