/**
 * Purpose: The admin screen that shows every uploaded image, profile pictures and campsite promo
 * images, and who uploaded it (US 03.06.01), and lets the admin remove one after confirming
 * (US 03.03.01).
 * Only admins can use it. Everyone else sees "Admins only" (US 03.11.01).
 * Outstanding issues: None.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-26: Removing owners and admin images (AI_Usage.md Claude #18)
 * - Claude (Anthropic), 2026-11-29: "Finish the remaining user stories: admin
 *   ratings/reviews/photos, shared lotteries with other owners, campsite rules, map and calendar"
 *   (AI_Usage.md Claude #26)
 * - Claude (Anthropic), 2026-11-29: Profile and admin screen redesign (AI_Usage.md Claude #30)
 */
package com.example.clasicampsite

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.clasicampsite.model.UploadedImage
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.PillTone
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.components.StatusPill
import com.example.clasicampsite.ui.theme.CampsiteTheme

/**
 * The admin's list of every uploaded image.
 *
 * @param navController used to go back
 */
@Composable
fun AdminImagesScreen(navController: NavController) {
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

    val viewModel: AdminImagesViewModel = viewModel()
    var imageToRemove by remember { mutableStateOf<UploadedImage?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ScreenHeader(
            title = "All images",
            subtitle = "Admin: profile pictures and campsite photos",
            onBack = { navController.popBackStack() },
        )
        if (viewModel.message.isNotBlank()) {
            Text(viewModel.message, style = MaterialTheme.typography.bodyMedium)
        }

        if (!viewModel.loaded) {
            Text("Loading...", color = CampsiteTheme.colors.muted)
        } else if (viewModel.images.isEmpty()) {
            Text("No images uploaded.", color = CampsiteTheme.colors.muted)
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).testTag("imageList"),
            ) {
                items(viewModel.images, key = { it.key }) { image ->
                    val picture = remember(image.image) { decodePicture(image.image) }
                    InfoCard {
                        StatusPill(
                            text = if (image.isCampsite) "Campsite photo" else "Profile picture",
                            tone = if (image.isCampsite) PillTone.Primary else PillTone.Neutral,
                        )
                        if (picture != null) {
                            Image(
                                bitmap = picture,
                                contentDescription = "Uploaded image",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .testTag("image_${image.key}"),
                            )
                        }
                        if (image.isCampsite) {
                            Text("Campsite: ${image.campsiteName}", style = MaterialTheme.typography.titleSmall)
                        }
                        Text("Uploaded by: ${image.uploaderName}", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            if (image.isCampsite) "Campsite ID: ${image.ownerId}" else "Device ID: ${image.ownerId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CampsiteTheme.colors.muted,
                        )
                        TextButton(
                            onClick = { imageToRemove = image },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.testTag("removeImageButton_${image.key}"),
                        ) {
                            Text("Remove image")
                        }
                    }
                }
            }
        }
    }

    val target = imageToRemove
    if (target != null) {
        AlertDialog(
            onDismissRequest = { imageToRemove = null },
            title = { Text("Remove image?") },
            text = {
                Text(
                    if (target.isCampsite) "This removes the campsite's photo. The campsite stays."
                    else "This removes the picture. The user's profile stays."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.removeImage(target)
                        imageToRemove = null
                    },
                    modifier = Modifier.testTag("confirmRemoveImageButton"),
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { imageToRemove = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}
