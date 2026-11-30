/**
 * Purpose: The screen an owner uses to add a new campsite (US 02.01.01, 02.01.02),
 * look at one they already made (US 02.01.04), and change it (US 02.01.03), including
 * an optional promo picture and map location, the available dates, the number of lottery
 * winners, and the campsite's own rules and cancellation policy (US 02.11.01).
 * Outstanding issues: None known.
 * The photo picker code is based on ProfileScreen.kt.
 */
package com.example.clasicampsite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.clasicampsite.ui.components.ScreenHeader
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ScreenHeader(
            title = title,
            onBack = { navController.popBackStack() },
            titleTag = "campsiteFormTitle",
        )

        if (!viewModel.loaded) {
            Text("Loading...")
            return@Column
        }

        val form = viewModel.form
        val readOnly = !viewModel.editing

        FormField("Name", form.name, readOnly, "campsiteNameField") {
            viewModel.form = form.copy(name = it)
        }
        FormField("Location", form.location, readOnly, "campsiteLocationField") {
            viewModel.form = form.copy(location = it)
        }
        FormField("Description and amenities", form.description, readOnly, "campsiteDescriptionField", singleLine = false) {
            viewModel.form = form.copy(description = it)
        }
        FormField("Max occupancy", form.maxOccupancy, readOnly, "campsiteOccupancyField", KeyboardType.Number) {
            viewModel.form = form.copy(maxOccupancy = it)
        }
        FormField("Price per night ($)", form.pricePerNight, readOnly, "campsitePriceField", KeyboardType.Decimal) {
            viewModel.form = form.copy(pricePerNight = it)
        }
        FormField("Tags (comma separated)", form.tags, readOnly, "campsiteTagsField") {
            viewModel.form = form.copy(tags = it)
        }
        /** the owner's own rules, which entrants must accept before reserving (US 02.11.01) */
        FormField("Rules and cancellation policy, one per line (optional)", form.rules, readOnly, "campsiteRulesField", singleLine = false) {
            viewModel.form = form.copy(rules = it)
        }

        /** Available dates and lottery winners, needed before the owner can draw winners */
        FormDateField("First available night", form.availableFrom, readOnly, "campsiteAvailableFromButton") {
            viewModel.form = form.copy(availableFrom = it)
        }
        FormDateField("Last available night", form.availableTo, readOnly, "campsiteAvailableToButton") {
            viewModel.form = form.copy(availableTo = it)
        }
        FormField("Number of lottery winners", form.numberOfWinners, readOnly, "campsiteWinnersField", KeyboardType.Number) {
            viewModel.form = form.copy(numberOfWinners = it)
        }

        /** Promo picture (optional, US 02.01.02) */
        if (picture != null) {
            Image(
                bitmap = picture,
                contentDescription = "Campsite picture",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(180.dp).testTag("campsiteImage"),
            )
        }
        if (viewModel.editing) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        pickImage.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("pickCampsiteImageButton"),
                ) {
                    Text(if (picture == null) "Add picture" else "Change picture")
                }
                if (picture != null) {
                    TextButton(
                        onClick = { viewModel.removeImage() },
                        modifier = Modifier.testTag("removeCampsiteImageButton"),
                    ) {
                        Text("Remove")
                    }
                }
            }
        }

        /** Map location (optional, US 02.01.02) */
        FormField("Latitude (optional)", form.latitude, readOnly, "campsiteLatitudeField") {
            viewModel.form = form.copy(latitude = it)
        }
        FormField("Longitude (optional)", form.longitude, readOnly, "campsiteLongitudeField") {
            viewModel.form = form.copy(longitude = it)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (viewModel.editing) {
                OutlinedButton(
                    onClick = { viewModel.findLocation() },
                    modifier = Modifier.testTag("findLocationButton"),
                ) {
                    Text("Find from location")
                }
            }
            val spot = form.mapLocation()
            if (spot != null) {
                OutlinedButton(
                    onClick = { openMap(context, spot.first, spot.second) },
                    modifier = Modifier.testTag("viewOnMapButton"),
                ) {
                    Text("View on map")
                }
            }
        }

        if (viewModel.editing) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val wasNew = viewModel.isNew
                        viewModel.save { if (wasNew) navController.popBackStack() }
                    },
                    modifier = Modifier.weight(1f).testTag("saveCampsiteButton"),
                ) {
                    Text(if (viewModel.isNew) "Register campsite" else "Save changes")
                }
                if (!viewModel.isNew) {
                    OutlinedButton(
                        onClick = { viewModel.cancelEditing() },
                        modifier = Modifier.testTag("cancelEditButton"),
                    ) {
                        Text("Cancel")
                    }
                }
            }
        } else if (viewModel.isOwner) {
            Button(
                onClick = { viewModel.startEditing() },
                modifier = Modifier.fillMaxWidth().testTag("editCampsiteButton"),
            ) {
                Text("Edit")
            }
            /** US 02.10.01: send a notification to everyone on this campsite's waitlist */
            OutlinedButton(
                onClick = { navController.navigate("notify_waitlist/$campsiteId") },
                modifier = Modifier.fillMaxWidth().testTag("notifyWaitlistButton"),
            ) {
                Text("Notify waitlist")
            }
        }

        Text(viewModel.message, modifier = Modifier.testTag("campsiteFormMessage"))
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
        modifier = Modifier.fillMaxWidth().testTag(tag),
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
 * @param onDateSelected called with the date the owner picks
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormDateField(
    label: String,
    date: LocalDate?,
    readOnly: Boolean,
    tag: String,
    onDateSelected: (LocalDate) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = { if (!readOnly) showPicker = true },
        modifier = Modifier.fillMaxWidth().testTag(tag),
    ) {
        Text(if (date == null) label else "$label: $date")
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