/**
 * Purpose: The screen an owner uses to add a new campsite (US 02.01.01, 02.01.02),
 * look at one they already made (US 02.01.04), and change it (US 02.01.03), including
 * an optional promo picture and map location, the available dates, the number of lottery
 * winners, and the campsite's own rules and cancellation policy (US 02.11.01).
 * Outstanding issues: None known.
 * The photo picker code is based on ProfileScreen.kt.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-24: Campsite photo and map location (AI_Usage.md Claude #15)
 * - Claude (Anthropic), 2026-11-27: Owner notifies the waitlist (AI_Usage.md Claude #22)
 * - Claude (Anthropic), 2026-11-30: grouped into cards to match the app's design
 *   (AI_Usage.md Claude #36)
 */
package com.example.clasicampsite

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.clasicampsite.ui.components.CampsitePhoto
import com.example.clasicampsite.ui.components.CapsLabel
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.theme.CampsiteTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
/**
 * One screen for both adding and editing. If there's no [campsiteId] it's a blank
 * form for a new campsite, otherwise it loads that campsite and locks the fields until
 * the owner hits Edit.
 *
 * @param navController used to go back after saving or cancelling
 * @param campsiteId the campsite to edit, or blank to add a new one
 */
@Composable
fun CampsiteFormScreen(navController: NavController, campsiteId: String = "") {
    val viewModel: CampsiteFormViewModel = viewModel()
    LaunchedEffect(campsiteId) { viewModel.start(campsiteId) }
    val context = LocalContext.current

    /** Opens Android's photo picker. When a photo is chosen, hand it to the ViewModel. */
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.setImage(uri)
    }

    /** Turns the saved text back into a picture (decodePicture is in ProfileScreen.kt). */
    val picture = remember(viewModel.form.image) { decodePicture(viewModel.form.image) }

    val title = when {
        viewModel.isNew -> "Register Campsite"
        viewModel.editing -> "Edit Campsite"
        else -> "Campsite Details"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(
            title = title,
            onBack = { navController.popBackStack() },
            titleTag = "campsiteFormTitle",
        )

        if (!viewModel.loaded) {
            Text("Loading...", color = CampsiteTheme.colors.muted)
            return@Column
        }

        val form = viewModel.form
        val readOnly = !viewModel.editing

        /** Promo picture (optional, US 02.01.02). With no photo, entrants see the cartoon scene. */
        Box {
            CampsitePhoto(
                image = form.image,
                sceneKey = campsiteId,
                contentDescription = "Campsite picture",
                modifier = Modifier.fillMaxWidth().height(170.dp).clip(MaterialTheme.shapes.large).testTag("campsiteImage"),
            )
            if (viewModel.editing) {
                Row(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (picture != null) {
                        FilledTonalButton(
                            onClick = { viewModel.removeImage() },
                            modifier = Modifier.height(36.dp).testTag("removeCampsiteImageButton"),
                        ) {
                            Text("Remove")
                        }
                    }
                    Button(
                        onClick = {
                            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.height(36.dp).testTag("pickCampsiteImageButton"),
                    ) {
                        Text(if (picture == null) "Add photo" else "Change photo")
                    }
                }
            }
        }

        /** US 02.01.02: name, place and amenities */
        InfoCard {
            CapsLabel("Basics")
            FormField("Name", form.name, readOnly, "campsiteNameField") {
                viewModel.form = form.copy(name = it)
            }
            FormField("Location", form.location, readOnly, "campsiteLocationField") {
                viewModel.form = form.copy(location = it)
            }
            FormField("Description and amenities", form.description, readOnly, "campsiteDescriptionField", singleLine = false) {
                viewModel.form = form.copy(description = it)
            }
        }

        InfoCard {
            CapsLabel("Guests & price")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormField("Max guests", form.maxOccupancy, readOnly, "campsiteOccupancyField", KeyboardType.Number, modifier = Modifier.weight(1f)) {
                    viewModel.form = form.copy(maxOccupancy = it)
                }
                FormField("Price / night ($)", form.pricePerNight, readOnly, "campsitePriceField", KeyboardType.Decimal, modifier = Modifier.weight(1f)) {
                    viewModel.form = form.copy(pricePerNight = it)
                }
            }
        }

        /** tags, and the owner's own rules that entrants accept before reserving (US 02.11.01) */
        InfoCard {
            CapsLabel("Tags & rules")
            FormField("Tags, e.g. lake, fire pit", form.tags, readOnly, "campsiteTagsField") {
                viewModel.form = form.copy(tags = it)
            }
            FormField("Rules, one per line (optional)", form.rules, readOnly, "campsiteRulesField", singleLine = false) {
                viewModel.form = form.copy(rules = it)
            }
        }

        /** US 02.04.04: the nights winners can stay, and how many win; needed before a draw */
        InfoCard {
            CapsLabel("Booking period")
            Text("Nights winners can stay", style = MaterialTheme.typography.bodySmall, color = CampsiteTheme.colors.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormDateField("First night", form.availableFrom, readOnly, "campsiteAvailableFromButton", Modifier.weight(1f)) {
                    viewModel.form = form.copy(availableFrom = it)
                }
                FormDateField("Last night", form.availableTo, readOnly, "campsiteAvailableToButton", Modifier.weight(1f)) {
                    viewModel.form = form.copy(availableTo = it)
                }
            }
            FormField("Number of lottery winners", form.numberOfWinners, readOnly, "campsiteWinnersField", KeyboardType.Number) {
                viewModel.form = form.copy(numberOfWinners = it)
            }
        }

        /** Map location (optional, US 02.01.02) */
        InfoCard {
            CapsLabel("Map location")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormField("Latitude", form.latitude, readOnly, "campsiteLatitudeField", modifier = Modifier.weight(1f)) {
                    viewModel.form = form.copy(latitude = it)
                }
                FormField("Longitude", form.longitude, readOnly, "campsiteLongitudeField", modifier = Modifier.weight(1f)) {
                    viewModel.form = form.copy(longitude = it)
                }
            }
            val spot = form.mapLocation()
            if (viewModel.editing || spot != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (viewModel.editing) {
                        OutlinedButton(
                            onClick = { viewModel.findLocation() },
                            modifier = Modifier.weight(1f).testTag("findLocationButton"),
                        ) {
                            Text("Find from location")
                        }
                    }
                    if (spot != null) {
                        OutlinedButton(
                            onClick = { openMap(context, spot.first, spot.second) },
                            modifier = Modifier.weight(1f).testTag("viewOnMapButton"),
                        ) {
                            Icon(painterResource(R.drawable.ic_pin), contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("View on map", modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }
        }

        /** success in teal, problems in red */
        if (viewModel.message.isNotBlank()) {
            val good = viewModel.message in setOf("Campsite registered", "Campsite updated", "Map location found")
            Text(
                viewModel.message,
                style = MaterialTheme.typography.bodyMedium,
                color = if (good) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("campsiteFormMessage"),
            )
        }

        if (viewModel.editing) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!viewModel.isNew) {
                    OutlinedButton(
                        onClick = { viewModel.cancelEditing() },
                        modifier = Modifier.weight(1f).height(52.dp).testTag("cancelEditButton"),
                    ) {
                        Text("Cancel")
                    }
                }
                Button(
                    onClick = {
                        val wasNew = viewModel.isNew
                        viewModel.save { if (wasNew) navController.popBackStack() }
                    },
                    modifier = Modifier.weight(2f).height(52.dp).testTag("saveCampsiteButton"),
                ) {
                    Text(if (viewModel.isNew) "Register campsite ›" else "Save changes")
                }
            }
        } else if (viewModel.isOwner) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                /** US 02.10.01: send a notification to everyone on this campsite's waitlist */
                OutlinedButton(
                    onClick = { navController.navigate("notify_waitlist/$campsiteId") },
                    modifier = Modifier.weight(1f).height(52.dp).testTag("notifyWaitlistButton"),
                ) {
                    Text("Notify waitlist")
                }
                Button(
                    onClick = { viewModel.startEditing() },
                    modifier = Modifier.weight(1f).height(52.dp).testTag("editCampsiteButton"),
                ) {
                    Text("Edit")
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * One labelled text field on the campsite form.
 *
 * @param label the label above the field
 * @param value the text in the field
 * @param readOnly true while the form is locked
 * @param tag test tag for the field
 * @param keyboardType which keyboard to show
 * @param singleLine false for the description, which can wrap
 * @param modifier size and spacing for the field, full width by default
 * @param onValueChange called with the new text when the owner types
 */
@Composable
private fun FormField(
    label: String,
    value: String,
    readOnly: Boolean,
    tag: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        readOnly = readOnly,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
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
 * A button showing a date on the campsite form. Tapping it opens a date picker, unless the form
 * is [readOnly].
 *
 * @param label shown when no date is picked yet
 * @param date the picked date, or null
 * @param readOnly true when the form is only being looked at
 * @param tag test tag for the button
 * @param modifier its width, such as a weight in a row
 * @param onDateSelected called with the date the owner picks
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormDateField(
    label: String,
    date: LocalDate?,
    readOnly: Boolean,
    tag: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onDateSelected: (LocalDate) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = { if (!readOnly) showPicker = true },
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ),
        border = BorderStroke(1.dp, CampsiteTheme.colors.line),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = modifier.height(56.dp).testTag(tag),
    ) {
        Icon(painterResource(R.drawable.ic_calendar), contentDescription = null, modifier = Modifier.size(16.dp))
        Column(modifier = Modifier.padding(start = 8.dp).weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = CampsiteTheme.colors.muted)
            Text(date?.toString() ?: "Pick a date", style = MaterialTheme.typography.bodyMedium)
        }
    }

    if (showPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onDateSelected(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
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
 * Opens Google Maps (or the web browser) at [latitude], [longitude].
 *
 * @param context used to start the maps app
 * @param latitude latitude to show
 * @param longitude longitude to show
 */
private fun openMap(context: Context, latitude: Double, longitude: Double) {
    val url = "https://www.google.com/maps/search/?api=1&query=$latitude,$longitude"
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: Exception) {
        Toast.makeText(context, "No app can open maps", Toast.LENGTH_SHORT).show()
    }
}