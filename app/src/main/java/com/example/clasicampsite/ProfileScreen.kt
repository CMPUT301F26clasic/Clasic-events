/**
 * Purpose: The user's profile screen, laid out like the Campsite design: a header with their
 * picture and name, then one card to edit their name, email and phone, turn notifications off,
 * pick a color blind mode and switch to owner mode (My Campsites), with Save changes at the
 * bottom. Under it are the app policy and a button to delete their profile. Admins also get a
 * "View as" setting to see the app as a regular user.
 * Outstanding issues: None.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-25: Admin roles and View as (AI_Usage.md Claude #17)
 * - Claude (Anthropic), 2026-11-27: Colour blind mode (WOW factor) (AI_Usage.md Claude #23)
 * - Claude (Anthropic), 2026-11-29: Profile and admin screen redesign (AI_Usage.md Claude #30)
 */
package com.example.clasicampsite

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.MainNavBar
import com.example.clasicampsite.ui.components.MainTab
import com.example.clasicampsite.ui.components.RoundIconButton
import com.example.clasicampsite.ui.theme.CampsiteTheme

/**
 * Turns picture saved as Base64 text back into an image, or null if there is none.
 *
 * @param text the picture as Base64 text
 * @return the picture, or null if there is none
 */
fun decodePicture(text: String): ImageBitmap? {
    if (text.isEmpty()) return null
    val bytes = Base64.decode(text, Base64.NO_WRAP)
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}

/**
 * Returns up to two initials from [name] for the avatar circle, or "?" if there is no name.
 *
 * @param name the user's name, e.g. "Manush Patel" gives "MP"
 * @return up to two capital letters, or "?"
 */
fun initials(name: String): String {
    val letters = name.trim().split(" ").filter { it.isNotBlank() }.take(2).map { it.first().uppercaseChar() }
    return if (letters.isEmpty()) "?" else letters.joinToString("")
}

/** The Profile screen. */
@Composable
fun ProfileScreen(navController: NavController) {
    val viewModel: ProfileViewModel = viewModel()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var photoMenuOpen by remember { mutableStateOf(false) }
    var colorMenuOpen by remember { mutableStateOf(false) }
    var viewAsMenuOpen by remember { mutableStateOf(false) }

    /** Opens Android's photo picker. When a photo is chosen, hand it to the ViewModel. */
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            viewModel.setImage(uri)
        }
    }

    /** Turns the saved text back into a picture. "remember" only redoes this when it changes. */
    val picture = remember(viewModel.profileImage) { decodePicture(viewModel.profileImage) }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .imePadding()
                .padding(bottom = 40.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RoundIconButton(
                icon = R.drawable.ic_back,
                contentDescription = "Back",
                onClick = { navController.popBackStack() },
                modifier = Modifier.testTag("backButton"),
            )

            /** header: picture (or initials), name, role and how many trips they have booked */
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (picture != null) {
                    Image(
                        bitmap = picture,
                        contentDescription = "Profile picture",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(64.dp).clip(CircleShape).testTag("profilePicture"),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            initials(viewModel.name),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (viewModel.name.isBlank()) "Your profile" else viewModel.name,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    val role = if (viewModel.admin) "Admin" else "Camper"
                    Text(
                        "$role · ${viewModel.tripCount} trips booked",
                        style = MaterialTheme.typography.bodySmall,
                        color = CampsiteTheme.colors.muted,
                        modifier = if (viewModel.admin) Modifier.testTag("adminLabel") else Modifier,
                    )
                }
                /** Edit photo: picks a new one, or offers to remove the current one */
                Box {
                    OutlinedButton(
                        onClick = {
                            if (picture == null) {
                                pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            } else {
                                photoMenuOpen = true
                            }
                        },
                        modifier = Modifier.testTag("pickImageButton"),
                    ) {
                        Text(if (picture == null) "Add photo" else "Edit photo")
                    }
                    DropdownMenu(expanded = photoMenuOpen, onDismissRequest = { photoMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Change photo") },
                            onClick = {
                                photoMenuOpen = false
                                pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.testTag("changeImageOption"),
                        )
                        DropdownMenuItem(
                            text = { Text("Remove photo") },
                            onClick = {
                                photoMenuOpen = false
                                viewModel.profileImage = ""
                            },
                            modifier = Modifier.testTag("removeImageButton"),
                        )
                    }
                }
            }

            if (!viewModel.loaded) {
                Text("Loading...")
            } else {
                /** details card: name, email, phone, then the settings, then the save button */
                InfoCard {
                    ProfileField("Name", viewModel.name, { viewModel.name = it }, "nameField")
                    ProfileField("Email", viewModel.email, { viewModel.email = it }, "emailField", "name@example.com")
                    ProfileField("Phone (optional)", viewModel.phone, { viewModel.phone = it }, "phoneField", "780-555-0123")
                    HorizontalDivider(color = CampsiteTheme.colors.line, modifier = Modifier.padding(top = 8.dp))

                    SettingRow(title = "Notifications") {
                        Switch(
                            checked = viewModel.notificationsEnabled,
                            onCheckedChange = { viewModel.notificationsEnabled = it },
                            modifier = Modifier.testTag("notificationsSwitch"),
                        )
                    }
                    HorizontalDivider(color = CampsiteTheme.colors.line)

                    /** tapping the row opens the 4 color blind modes; a pick shows and saves right away */
                    Box {
                        SettingRow(
                            title = "Colour-blind mode",
                            subtitle = ColorBlindMode.label(),
                            subtitleTag = "colorModeLabel",
                            onClick = { colorMenuOpen = true },
                            rowTag = "colorModeButton",
                        ) {
                            Chevron()
                        }
                        DropdownMenu(expanded = colorMenuOpen, onDismissRequest = { colorMenuOpen = false }) {
                            for ((value, label) in ColorBlindMode.options) {
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        viewModel.setColorMode(value)
                                        colorMenuOpen = false
                                    },
                                    modifier = Modifier.testTag("colorMode_$value"),
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = CampsiteTheme.colors.line)

                    /** admins can switch between seeing the app as an admin or as a regular user */
                    if (viewModel.admin) {
                        Box {
                            SettingRow(
                                title = "View as",
                                subtitle = if (AdminAccess.viewAsUser) "User" else "Admin",
                                onClick = { viewAsMenuOpen = true },
                                rowTag = "viewAsButton",
                            ) {
                                Chevron()
                            }
                            DropdownMenu(expanded = viewAsMenuOpen, onDismissRequest = { viewAsMenuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Admin") },
                                    onClick = {
                                        AdminAccess.viewAsUser = false
                                        viewAsMenuOpen = false
                                    },
                                    modifier = Modifier.testTag("viewAsAdminOption"),
                                )
                                DropdownMenuItem(
                                    text = { Text("User") },
                                    onClick = {
                                        AdminAccess.viewAsUser = true
                                        viewAsMenuOpen = false
                                    },
                                    modifier = Modifier.testTag("viewAsUserOption"),
                                )
                            }
                        }
                        HorizontalDivider(color = CampsiteTheme.colors.line)
                    }

                    /** owners manage their campsites from My Campsites, like the design's owner mode */
                    SettingRow(
                        title = "Switch to owner mode",
                        subtitle = "Your campsites, lotteries and bookings",
                        onClick = { navController.navigate("my_campsites") },
                        rowTag = "ownerModeButton",
                    ) {
                        Chevron()
                    }

                    Button(
                        onClick = { viewModel.save() },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("saveButton"),
                    ) {
                        Text("Save changes")
                    }
                    if (viewModel.message.isNotBlank()) {
                        Text(
                            viewModel.message,
                            color = if (viewModel.message == "Profile saved") MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.error,
                        )
                    }
                }

                /** app policy sits in its own card under Save changes */
                InfoCard {
                    SettingRow(
                        title = "App policy and guidelines",
                        onClick = { navController.navigate("policy") },
                        rowTag = "policyButton",
                    ) {
                        Chevron()
                    }
                }

                TextButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally).testTag("deleteButton"),
                ) {
                    Text("Delete my profile", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        MainNavBar(navController = navController, selected = MainTab.Profile)
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete profile?") },
            text = { Text("This removes your saved details. It can't be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.delete { navController.popBackStack() }
                    },
                    modifier = Modifier.testTag("confirmDeleteButton"),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

/**
 * A labelled text box from the details card: the label sits above a round pill-shaped box,
 * like the design.
 *
 * @param label the words above the box
 * @param value what is typed in the box
 * @param onValueChange called with the new text when the user types
 * @param tag testTag for the box
 * @param placeholder grey hint shown while the box is empty, or null for none
 */
@Composable
private fun ProfileField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    tag: String,
    placeholder: String? = null,
) {
    Text(label, style = MaterialTheme.typography.labelLarge, color = CampsiteTheme.colors.muted)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        placeholder = { if (placeholder != null) Text(placeholder) },
        shape = CircleShape,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.background,
            focusedContainerColor = MaterialTheme.colorScheme.background,
            unfocusedBorderColor = CampsiteTheme.colors.line,
        ),
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

/**
 * One row of the settings card: a title, an optional grey line under it, and something on the
 * right such as a switch or an arrow.
 *
 * @param title the setting's name
 * @param subtitle the grey line under the title, or null for none
 * @param subtitleTag testTag for the grey line, or null for none
 * @param onClick called when the row is tapped, or null if only the right side is tappable
 * @param rowTag testTag for the whole row, or null for none
 * @param trailing what goes at the right end of the row
 */
@Composable
private fun SettingRow(
    title: String,
    subtitle: String? = null,
    subtitleTag: String? = null,
    onClick: (() -> Unit)? = null,
    rowTag: String? = null,
    trailing: @Composable () -> Unit,
) {
    var modifier = Modifier.fillMaxWidth()
    if (onClick != null) modifier = modifier.clickable { onClick() }
    if (rowTag != null) modifier = modifier.testTag(rowTag)
    Row(
        modifier = modifier.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = CampsiteTheme.colors.muted,
                    modifier = if (subtitleTag != null) Modifier.testTag(subtitleTag) else Modifier,
                )
            }
        }
        trailing()
    }
}

/** The small right arrow at the end of a tappable setting row. */
@Composable
private fun Chevron() {
    Icon(
        painter = painterResource(R.drawable.ic_chevron_right),
        contentDescription = null,
        tint = CampsiteTheme.colors.muted,
        modifier = Modifier.size(18.dp),
    )
}